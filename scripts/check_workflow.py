"""Check committed workflow structure only; no model/network calls or trust edits."""
from pathlib import Path
import tomllib

root = Path(__file__).resolve().parents[1]
config = tomllib.loads((root / '.codex/config.toml').read_text(encoding='utf-8'))
assert config['model'] == 'gpt-5.6-luna'
assert config['model_reasoning_effort'] == 'low'
assert config['agents']['enabled'] is False, 'Revisit this check after enforcement validation'
assert config['agents']['max_concurrent_threads_per_session'] == 2
assert config['agents']['max_depth'] == 1
assert config['agents']['default_subagent_model'] == 'gpt-5.6-luna'
assert config['agents']['default_subagent_reasoning_effort'] == 'low'
assert config['features']['multi_agent_v2'] is False
for role in ('explorer', 'worker', 'reviewer'):
    agent = tomllib.loads((root / f'.codex/agents/opule_{role}.toml').read_text(encoding='utf-8'))
    assert agent['name'] == f'opule_{role}'
    assert agent['description'] and agent['developer_instructions']
    assert agent['model'] == config['model']
    assert agent['model_reasoning_effort'] == 'low'
for name in ('AGENTS.md', 'docs/handoff.md', 'docs/workflow.md'):
    assert (root / name).is_file(), name
assert not any(path.name.lower() == 'readme.md' for path in root.iterdir())
print('PASS: project config, three role definitions, handoff and README deferral')
print('Scope: structural validation only; no routing/enforcement or live model checks')
