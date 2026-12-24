# Contacts

A minimal Android contacts app with a pure-black interface and white accents.

- Lists contacts stored on the phone and their phone numbers.
- Search by contact name or phone number.
- Tap a contact to see all saved phone numbers.
- Use the bottom-right plus button to open an in-app form and save a name and phone number to the phone's contacts.
- Pull down on the list to refresh.
- No favorites, no recents, no call history, and no extra tabs.

Native Kotlin app. Build with Java 17, the Android SDK and Gradle 9.5.1: `gradle -p android assembleRelease`. CI signs release builds with the key in the `CONTACTS_*` repository secrets. Pushing a `v*` tag publishes a GitHub release.
