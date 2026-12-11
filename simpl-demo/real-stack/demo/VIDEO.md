# demo.mp4: how it is made

Captioned demo video with a spoken voice-over (Kokoro, voice af_heart, `demo/tts.py`, mixed per clip by `demo/mux.py`), 1920x1080, H.264, about 8 minutes. One participant's life in a data space, through the real UIs.

Re-record (about 4 minutes clean start, about 8 minutes recording, about 1 minute join):

    bash demo/record.sh              # clean-start.sh, then record.py for all acts, then ffmpeg join into demo/demo.mp4
    bash demo/record.sh --no-clean   # stacks were just started clean
    bash demo/record.sh --join       # only re-join the clips in demo/clips

Needs the three stacks' images, Docker, `/opt/homebrew/bin/ffmpeg`, and Python with Playwright and chromium (venv `/private/tmp/pwvenv`, or `demo/.pwvenv` is created).
`demo/record.py` reuses the functions of `demo/run-story.py` (APIs, stub programming, real counts); `demo/reclib.py` holds the browser recording and the caption and card overlay.
Acts 2 to 4 change the stacks, so every recording needs a clean start. Clips (one webm and one mp4 per act) are kept in `demo/clips/` (git-ignored).
The Off-boarding UI now runs in the demo-offboarding stack (service `ui`, port 24733, image of the factory run, realm redirect URI added); the Identity Provider list it shows is a WireMock stub programmed by `record.py`.

Scenes:
1. Title card.
2. Act 1, Onboarding UI: applicant creates the request, uploads the statute, submits; notary approves (the consumer organisation is onboarded off screen through the API).
3. Act 2: terminal card for the publication (SD tooling has no UI), catalogue UI search, details, Get Data wizard (negotiation, transfer details, transfer), card with the real EDC states.
4. Act 3, Off-boarding UI: attempt 1 STOPPED with both failed checks; cards for the real counts, the revocation of the offering and the simulated contract ledger; attempt 2 COMPLETED.
5. Act 4: cards with real output (catalogue request 200, negotiation and transfer stuck, NullPointerException in the receiver) and the finding.
6. Closing cards: real and simulated, where the code is.

Waits are short (about 6 s negotiation and transfer in the UI), so nothing is sped up. The long waits of act 4 (about 2 minutes of retries) happen off screen before the cards are recorded. Captions: `demo/CAPTIONS.md`.
