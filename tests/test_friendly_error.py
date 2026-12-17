"""Check the short Burmese messages shown when Gemini refuses a request."""
import unittest

from crash_flow import friendly_error

# What Google answered when a personal key's project hit its monthly spending cap.
SPEND_CAP = RuntimeError(
    'Gemini API error 429: {"error":{"message":"Your project has exceeded its monthly spending cap. '
    "Please go to AI Studio at https://aistudio.google.com/spend to manage your project spend cap. "
    'Learn more at https://aistudio.google.com/docs/billing#project-spend-caps. ","code":"too_many_requests"}}'
)
# A free-tier quota or rate limit: this one does pass if you wait.
RATE_LIMIT = RuntimeError(
    'Gemini API error 429: {"error":{"code":429,"message":"You exceeded your current quota, '
    'please check your plan and billing details.","status":"RESOURCE_EXHAUSTED"}}'
)
WAIT = "သုံးနိုင်တဲ့ အကြိမ်ရေ ပြည့်သွားပြီ - ခဏစောင့်ပါ"


class FriendlyErrorTest(unittest.TestCase):
    def test_spend_cap_on_own_key_points_to_ai_studio(self):
        message = friendly_error(SPEND_CAP)
        self.assertIn("aistudio.google.com/spend", message)
        self.assertNotEqual(message, WAIT)

    def test_spend_cap_on_a_code_does_not_send_the_user_to_ai_studio(self):
        # A Code runs on the owner's key; its user can't raise that cap.
        self.assertEqual(friendly_error(SPEND_CAP, code=True), WAIT)

    def test_other_429_still_says_wait(self):
        self.assertEqual(friendly_error(RATE_LIMIT), WAIT)
        self.assertEqual(friendly_error(RATE_LIMIT, code=True), WAIT)

    def test_unrelated_errors_are_unchanged(self):
        self.assertEqual(friendly_error(RuntimeError("Gemini API error 404: model not found")),
                         "Model နာမည် မှားနေပါတယ် - Settings မှာစစ်ပါ")
        self.assertEqual(friendly_error(RuntimeError("Gemini API error 400: API_KEY_INVALID")),
                         "API key မှားနေပါတယ် - Settings မှာစစ်ပါ")


if __name__ == "__main__":
    unittest.main()
