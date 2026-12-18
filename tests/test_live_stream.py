"""Check the real JSON frame size without opening a socket or microphone."""
import ast
import base64
import json
from pathlib import Path
import queue
import threading
import unittest
from unittest.mock import Mock


class LiveStreamTest(unittest.TestCase):
    def setUp(self):
        path = Path(__file__).resolve().parents[1] / "myanmar_flow.py"
        tree = ast.parse(path.read_text(encoding="utf-8"))
        cls = next(n for n in tree.body if isinstance(n, ast.ClassDef) and n.name == "LiveTranscriber")
        scope = dict(SAMPLE_RATE=16000, base64=base64, json=json)
        exec(compile(ast.Module(body=[cls], type_ignores=[]), str(path), "exec"), scope)
        self.live = object.__new__(scope["LiveTranscriber"])
        self.live.done = threading.Event()
        self.live.chunks = queue.Queue()
        self.live.ws = Mock()

    def test_slow_setup_preserves_audio_and_ends_once(self):
        chunks = [bytes(range(256)) * 500, b"", b"ab" * 8000] + [b"cd" * 512] * 100
        for chunk in chunks:
            self.live.feed(chunk)
        self.live.feed(None)
        self.live.stream_audio()
        frames = [call.args[0] for call in self.live.ws.send.call_args_list]
        self.assertTrue(all(len(frame.encode()) <= 64 * 1024 for frame in frames))
        inputs = [json.loads(frame)["realtimeInput"] for frame in frames]
        self.assertEqual(inputs.pop(), {"activityEnd": {}})
        audio = b"".join(base64.b64decode(item["audio"]["data"]) for item in inputs)
        self.assertEqual(audio, b"".join(chunks))

    def test_cancel_stops_backlog(self):
        self.live.ws.send.side_effect = lambda _: self.live.done.set()
        self.live.feed(bytes(100000))
        self.live.feed(None)
        self.live.stream_audio()
        self.live.ws.send.assert_called_once()
