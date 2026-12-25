# Rules for coding agents
- Read docs/BUILD_GUIDE.md sections 1-5 before any change, then the milestone named in the task.
- Kotlin + Jetpack Compose only. No Flutter, React Native or Java UI code.
- Use the interfaces in BUILD_GUIDE section 7 exactly; do not rename them.
- Never claim something works on a call unless a human tested it on a phone. Say "needs phone test".
- Never hide failures: silent audio, missing permissions and engine errors must be logged and shown.
- Never upload audio or transcripts. The only network call allowed is the optional judge.
- Never touch emergency calls. Never store call audio outside debug builds.
- Do not add libraries not listed in BUILD_GUIDE section 5 without asking.
- After each change: build, run unit tests, and list what must be tested on a real phone.
