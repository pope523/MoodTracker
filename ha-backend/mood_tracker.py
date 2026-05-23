"""
Pyscript service for Home Assistant — logs mood entries to a JSONL file.

Install: copy to /config/pyscript/mood_tracker.py on your HA instance.

Requires pyscript config in configuration.yaml:
  pyscript:
    allow_all_imports: true
    hass_is_global: true
"""

import json as json_mod
import subprocess as sp_mod

LOG_FILE = "/config/mood_tracker/mood_log.jsonl"

@service
def mood_tracker_log(timestamp=None, voice_transcript=None):
    """Log a mood entry to the JSONL file."""
    entry = json_mod.dumps({
        "timestamp": timestamp or "",
        "voice_transcript": voice_transcript or ""
    })
    # subprocess.run is a real stdlib function, safe for pyscript task.executor
    cmd = ["sh", "-c", "echo '" + entry + "' >> " + LOG_FILE]
    task.executor(sp_mod.run, cmd, check=True)
    log.info(f"Mood entry logged to file")
