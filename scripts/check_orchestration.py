"""Verify Tokebako routing and limits with a local scripted Responses API."""
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import json
import os
from pathlib import Path
import subprocess
from tempfile import TemporaryDirectory
from threading import Thread

ROOT = Path(__file__).resolve().parents[1]
PROMPT = 'OPULE_MOCK_PRIMARY: exercise the orchestration preset. No file changes.'
DONE = {
    'id': 'msg_done', 'type': 'message', 'role': 'assistant', 'status': 'completed',
    'content': [{'type': 'output_text', 'text': 'mock done', 'annotations': []}],
}


def call(label, name, args, namespace='multi_agent_v1'):
    return {
        'type': 'function_call', 'namespace': namespace, 'name': name, 'id': 'fc_' + label,
        'call_id': label, 'status': 'completed', 'arguments': json.dumps(args),
    }


def spawn(label, role, namespace='multi_agent_v1'):
    return call(label, 'spawn_agent', {
        'agent_type': 'opule_' + role, 'task_name': label, 'message': 'OPULE_MOCK_CHILD_' + label,
    }, namespace)


def tool_results(payload):
    return {item['call_id']: item['output'] for item in payload['input']
            if item['type'] == 'function_call_output'}


def request_messages(payload):
    return json.dumps([item for item in payload['input'] if item['type'] == 'message'])


def next_items(mode, primary, results):
    if not primary:
        return [spawn('nested', 'explorer')] if mode == 'depth' and not results else [DONE]
    if mode == 'solo':
        return [DONE] if results else [spawn('blocked', 'explorer', 'collaboration')]
    if not results:
        if mode == 'depth':
            return [spawn('explorer', 'explorer')]
        return [spawn(label, role) for label, role in (('explorer', 'explorer'), ('worker', 'worker'), ('over_limit', 'reviewer'))]
    target = json.loads(results['explorer'])['agent_id']
    if 'wait_explorer' not in results:
        return [call('wait_explorer', 'wait_agent', {'targets': [target]})]
    if mode == 'depth':
        return [DONE]
    if 'close_explorer' not in results:
        return [call('close_explorer', 'close_agent', {'target': target})]
    if 'reviewer' not in results:
        return [spawn('reviewer', 'reviewer')]
    if 'wait_reviewer' not in results:
        target = json.loads(results['reviewer'])['agent_id']
        return [call('wait_reviewer', 'wait_agent', {'targets': [target]})]
    return [DONE]


def run_mock(mode):
    observed = []

    class Responses(BaseHTTPRequestHandler):
        def log_message(self, *_args):
            pass

        def do_POST(self):
            payload = json.loads(self.rfile.read(int(self.headers['Content-Length'])))
            observed.append(payload)
            items = next_items(mode, PROMPT in request_messages(payload), tool_results(payload))
            events = [{'type': 'response.created', 'response': {'id': 'resp_opule_mock'}}]
            for index, item in enumerate(items):
                for state in ('added', 'done'):
                    events.append({'type': 'response.output_item.' + state, 'output_index': index, 'item': item})
            events.append({'type': 'response.completed', 'response': {'id': 'resp_opule_mock'}})
            body = ''.join('data: ' + json.dumps(event) + '\n\n' for event in events).encode()
            self.send_response(200)
            self.send_header('Content-Type', 'text/event-stream')
            self.send_header('Content-Length', str(len(body)))
            self.end_headers()
            self.wfile.write(body)

    with TemporaryDirectory(prefix='opule-codex-') as home, ThreadingHTTPServer(('127.0.0.1', 0), Responses) as server:
        thread = Thread(target=server.serve_forever, daemon=True)
        thread.start()
        Path(home, 'config.toml').write_text(f"""
model_provider = "opule_mock"
[model_providers.opule_mock]
name = "OPULE loopback mock"
base_url = "http://127.0.0.1:{server.server_port}/v1"
wire_api = "responses"
[projects.{json.dumps(str(ROOT))}]
trust_level = "trusted"
""", encoding='utf-8')
        try:
            args = ['codex', 'exec', '--strict-config', '--ephemeral', '--sandbox', 'read-only',
                    '--disable', 'deferred_tool_world_state', '--disable', 'incremental_tools']
            if mode == 'solo':
                args += ['-m', 'gpt-6.2-astra', '-c', 'model_reasoning_effort="high"', '-c', 'agents.enabled=false']
            subprocess.run([*args, PROMPT], cwd=ROOT, timeout=30, check=True, capture_output=True,
                           env={'PATH': os.environ['PATH'], 'HOME': home, 'CODEX_HOME': home, 'LANG': 'C.UTF-8'})
        finally:
            server.shutdown()
            thread.join()

    assert observed, f'{mode}: no requests reached the mock'
    model = ('gpt-6.2-astra', 'high') if mode == 'solo' else ('gpt-5.6-luna', 'low')
    actual_models = {(payload['model'], payload['reasoning']['effort']) for payload in observed}
    assert actual_models == {model}, actual_models
    results = {key: value for payload in observed for key, value in tool_results(payload).items()}
    child_messages = [request_messages(payload) for payload in observed if PROMPT not in request_messages(payload)]

    if mode == 'cap':
        assert 'agent thread limit reached' in results['over_limit'], results
        assert 'completed' in json.loads(results['close_explorer'])['previous_status'], results
        assert 'agent_id' in json.loads(results['reviewer']), results
        assert all(any('OPULE_MOCK_CHILD_' + label in message for message in child_messages)
                   for label in ('explorer', 'worker', 'reviewer')), child_messages
        print('PASS: Luna/low primary and three roles, V1 cap and reuse after closing a completed slot')
    elif mode == 'depth':
        assert 'unsupported call' in results['nested'], results
        assert not any('OPULE_MOCK_CHILD_nested' in message for message in child_messages), child_messages
        print('PASS: nested spawn refused with a free slot and no grandchild request')
    else:
        assert 'unsupported call' in results['blocked'] and not child_messages, results
        print('PASS: Astra/high solo override, spawning unavailable')


if __name__ == '__main__':
    for scenario in ('cap', 'depth', 'solo'):
        run_mock(scenario)
    print('Loopback only. No live model turns.')
