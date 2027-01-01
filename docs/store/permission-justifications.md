# Permission declarations and justifications

Paste these into Play Console → App content → Sensitive permissions /
Permissions declaration forms. All permissions are requested at runtime in
context; none are required to open the app or browse before sign-in.

| Permission | Why RAFIQ needs it | Where used in code |
|---|---|---|
| `INTERNET` | Sign-in, marketplace, AI proxy, maps, nearby hospitals | Retrofit/OkHttp, osmdroid |
| `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | Show your position on the map, look up nearby hospitals, and include a location link in an SOS SMS. Not used in the background except while the user-started live tracking foreground service is running (local display only). | `LocationRelay`, `HospitalViewModel`, `LiveTrackingViewModel`, `SosAlertSender` |
| `SEND_SMS` | Core SOS feature: sends an emergency SMS to the contact the user saved. Never sends marketing or automatic messages without the user's SOS/fall action. | `SosAlertSender`, `FallSensorService`, `SosScreen` |
| `CALL_PHONE` | One-tap call buttons for the user's emergency contact and for hospital/assistant phone numbers shown in the app. | `ContactsScreen`, `HospitalScreen`, booking screens |
| `CAMERA` | Sign language practice uses the front camera with on-device MediaPipe gesture recognition. Frames are not stored or uploaded. | Sign language practice screens |
| `RECORD_AUDIO` | Voice commands and speech-to-text for the AI assistant; audio is processed by the device speech recognizer. | Voice input in chat/voice screens |
| `POST_NOTIFICATIONS` | Foreground-service notifications for fall detection and live tracking, medication reminders, and SOS countdown alerts. | `FallSensorService`, `LocationShareService`, `MedicationAlarmReceiver` |
| `FOREGROUND_SERVICE` | Fall detection and live tracking need a visible ongoing notification while running. | `AndroidManifest.xml` services |
| `FOREGROUND_SERVICE_SPECIAL_USE` | Fall detection continuously reads the accelerometer while the screen is off; subtype description: "Accelerometer fall detection that triggers an emergency SOS". | `FallSensorService` |
| `FOREGROUND_SERVICE_LOCATION` | User-started live tracking foreground service. Location is shown on-device and is not uploaded. | `LocationShareService` |
| `VIBRATE` | Haptic feedback for accessibility controls, SOS countdown, and fall alerts. | `HapticFeedback`, `SosScreen`, `FallSensorService` |

## Removed permissions
The app no longer requests `BLUETOOTH_SCAN`, `BLUETOOTH_CONNECT`,
`MODIFY_AUDIO_SETTINGS`, `USE_FULL_SCREEN_INTENT`, `SCHEDULE_EXACT_ALARM`, or
`USE_EXACT_ALARM`; none of those capabilities are used.

## Foreground service declarations (Play Console)
- **Fall detection** (`FallSensorService`): special use, subtype
  "Accelerometer fall detection that triggers an emergency SOS". Started by the
  user from Fall Detection settings; shows a persistent notification; stops
  when the user turns it off.
- **Live location** (`LocationShareService`): location. Started by the user
  from Live Tracking; shows a persistent notification; stops when the user ends
  sharing.

## Prominent disclosure text (recommended)
Use this wording if Play asks for an in-app disclosure for location or SMS:

> RAFIQ uses your location to show your position on the map and find nearby
> hospitals, and to include a map link in the SOS SMS you send. Live tracking
> stays on your device. RAFIQ sends an emergency SMS only when you press SOS or
> fall detection triggers after its cancel window.
