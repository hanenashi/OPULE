"""Read effective CLI config through app-server; never starts a model turn."""
import json
from pathlib import Path
import queue
import shutil
import subprocess
import threading
import time

root = Path(__file__).resolve().parents[1]
executable = shutil.which('codex')
if not executable:
    raise SystemExit('codex is not on PATH')
proc = subprocess.Popen(
    [executable, 'app-server', '--strict-config'], cwd=root,
    stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.PIPE,
    text=True, encoding='utf-8', errors='replace',
)
messages = queue.Queue()
errors = []

def read_stdout():
    for line in proc.stdout:
        try:
            messages.put(json.loads(line))
        except json.JSONDecodeError:
            pass

def read_stderr():
    for line in proc.stderr:
        errors.append(line)

threading.Thread(target=read_stdout, daemon=True).start()
threading.Thread(target=read_stderr, daemon=True).start()

def send(message):
    proc.stdin.write(json.dumps(message) + '\n')
    proc.stdin.flush()

def request(number, method, params):
    send({'id': number, 'method': method, 'params': params})
    deadline = time.monotonic() + 25
    while time.monotonic() < deadline:
        try:
            message = messages.get(timeout=0.5)
        except queue.Empty:
            if proc.poll() is not None:
                raise RuntimeError('app-server exited before responding')
            continue
        if message.get('id') == number:
            if 'error' in message:
                raise RuntimeError(str(message['error']))
            return message['result']
    raise TimeoutError(f'{method} did not respond within 25 seconds')

try:
    initialized = request(1, 'initialize', {
        'clientInfo': {'name': 'opule_workflow_check', 'version': '0.1.0'},
        'capabilities': {'experimentalApi': True},
    })
    send({'method': 'initialized'})
    result = request(2, 'config/read', {'includeLayers': True, 'cwd': str(root)})
    config = result['config']
    # Print only workflow settings, never provider/auth/environment configuration.
    for key in ('model', 'model_reasoning_effort', 'agents'):
        print(f'{key}: {json.dumps(config.get(key), ensure_ascii=False)}')
    layers = result.get('layers') or []
    loaded = any(
        isinstance(layer.get('config'), dict)
        and layer['config'].get('model') == 'gpt-5.6-luna'
        and layer['config'].get('agents', {}).get('max_depth') == 1
        and not layer.get('disabledReason')
        for layer in layers
    )
    print('OPULE project layer loaded:', loaded)
    assert loaded, 'Project config not confirmed; check exact-checkout trust'
    assert config['model'] == 'gpt-5.6-luna'
    assert config['model_reasoning_effort'] == 'low'
    agents = config['agents']
    assert agents['enabled'] is False
    assert agents['max_concurrent_threads_per_session'] == 2
    assert agents['max_depth'] == 1
    print('PASS: effective CLI project defaults; no model turns or paid calls')
    print('Not checked: desktop chat loading, role routing, provider availability, enforcement')
finally:
    proc.kill()
    proc.communicate(timeout=5)
