"""A recording must never vanish without a word: empty live results fall back to
sending the recording, and "nothing heard" is logged and shown."""
import queue
import threading
import time
import unittest
from types import SimpleNamespace
from unittest.mock import Mock, patch

import numpy as np

import crash_flow
from crash_flow import App, LiveTranscriber

ONE_SECOND = np.full(crash_flow.SAMPLE_RATE, 1000, dtype=np.int16)


def finished_live(finals=(), interim=""):
    """A LiveTranscriber whose session has ended, without opening a socket."""
    live = LiveTranscriber.__new__(LiveTranscriber)
    live.chunks, live.finals, live.interim = queue.Queue(), list(finals), interim
    live.error, live.ws, live.cancelled = None, None, False
    live.done = threading.Event()
    live.done.set()
    return live


class LiveFinishTest(unittest.TestCase):
    def test_keeps_the_words_shown_when_no_final_transcript_arrived(self):
        self.assertEqual(finished_live(interim=" မင်္ဂလာပါ ").finish(), "မင်္ဂလာပါ")

    def test_prefers_the_final_transcript(self):
        self.assertEqual(finished_live(finals=["one", "", "two"], interim="tw").finish(), "one two")

    def test_nothing_heard_is_empty(self):
        self.assertEqual(finished_live().finish(), "")


class TranscribeFallbackTest(unittest.TestCase):
    def run_transcribe(self, live):
        app = SimpleNamespace(cfg={})
        with patch.object(crash_flow, "transcribe", return_value="from the recording") as batch:
            text = App.transcribe(app, ONE_SECOND, live)
        return text, batch

    def test_empty_live_result_sends_the_recording(self):
        text, batch = self.run_transcribe(Mock(finish=Mock(return_value="")))
        self.assertEqual(text, "from the recording")
        batch.assert_called_once()

    def test_live_text_is_used_without_a_second_request(self):
        text, batch = self.run_transcribe(Mock(finish=Mock(return_value="live words")))
        self.assertEqual(text, "live words")
        batch.assert_not_called()

    def test_live_error_still_sends_the_recording(self):
        text, batch = self.run_transcribe(Mock(finish=Mock(side_effect=RuntimeError("Live connection closed"))))
        self.assertEqual(text, "from the recording")
        batch.assert_called_once()


def fake_app(text):
    return SimpleNamespace(
        cfg={"polish": False, "keep_in_clipboard": True, "pro_code": "", "api_key": "test"},
        transcribe=Mock(return_value=text), enabled=True, set_state=Mock(), beep=Mock(),
        refresh_balance=Mock(), stats=Mock(), history=[], update_menu=Mock(),
    )


class ProcessTest(unittest.TestCase):
    def test_nothing_recognised_is_logged_and_shown(self):
        app = fake_app("")
        with self.assertLogs(crash_flow.log, "INFO") as logs:
            App.process(app, ONE_SECOND, "dictate")
        self.assertIn("No speech recognised in 1.0s of audio", logs.output[-1])
        app.set_state.assert_called_once_with("idle", crash_flow.NO_SPEECH)

    def test_recognised_text_is_still_pasted(self):
        app = fake_app("hello")
        with (
            patch.object(crash_flow, "paste_text") as paste,
            patch.object(crash_flow, "fix_words", side_effect=lambda cfg, text: text),
            patch.object(crash_flow, "find_snippet", return_value=None),
        ):
            App.process(app, ONE_SECOND, "dictate")
        paste.assert_called_once_with("hello", keep=True)
        self.assertEqual(app.set_state.call_args.args[0], "done")


def stopping_app(audio, held):
    live = Mock()
    app = SimpleNamespace(
        recording=True, locked=False, recorder=Mock(stop=Mock(return_value=audio)), live=live,
        beep=Mock(), started_at=time.time() - held, cfg={"min_seconds": 0.4}, set_state=Mock(),
        mode="dictate",
    )
    return app, live


class FinishRecordingTest(unittest.TestCase):
    def test_no_audio_from_the_microphone_is_logged_and_shown(self):
        app, live = stopping_app(None, held=1.2)
        with self.assertLogs(crash_flow.log, "WARNING") as logs:
            App.finish_recording(app)
        self.assertIn("No audio arrived from the microphone", logs.output[0])
        app.set_state.assert_called_once_with("idle", crash_flow.NO_MIC_AUDIO)
        live.cancel.assert_called_once()

    def test_a_short_tap_stays_quiet(self):
        app, live = stopping_app(None, held=0.1)
        with self.assertNoLogs(crash_flow.log):
            App.finish_recording(app)
        app.set_state.assert_called_once_with("idle")


if __name__ == "__main__":
    unittest.main()
