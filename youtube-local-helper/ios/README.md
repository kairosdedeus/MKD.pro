# YouMp3Tube iOS UX demo

This is a local, interactive usability prototype. It demonstrates individual and playlist flows, selecting tracks, choosing a Files folder, per-track progress, overall progress, and the completion action. It deliberately does not download audio or create MP3 files.

## Install on a personal iPhone from Xcode

1. Open `YouMp3Tube/YouMp3Tube.xcodeproj` in Xcode.
2. Connect and unlock the iPhone, then accept the Trust prompt on the phone.
3. Select the iPhone as the run destination.
4. In **Signing & Capabilities**, select a Personal Team for this app. Xcode may ask you to add your Apple Account.
5. Press **Run**. A free Personal Team signature is for personal testing and may expire; Xcode can reinstall it.

The bundle in `../dist/ios/YouMp3Tube-iOS-UX-Demo-unsigned.zip` is not directly installable because it has no Apple device signature. The Xcode project is prepared for signing by Xcode.
