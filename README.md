UniFi Garage UniFi Garage

<img width="120" height="120" alt="Blue Garage Door App Icon" src="https://github.com/user-attachments/assets/6de35e2a-dd9b-4612-9691-deb3b35dbc79" />

An Android app and home-screen widget that shows the open/closed state of a garage door and opens or closes it with one tap. It talks to a UniFi Protect system through the Ubiquiti Site Manager Cloud Connector, so it works from Wi-Fi or cellular without opening ports on your network.

The garage door is controlled by a UniFi USL-Relay and its state is read from a UniFi All-in-One Sensor on the door.

Features
Home-screen widget (3×1) showing the door's state (Open, Closed, or Unknown) with a button that sends the command.
Button changes with state: "Open" with an up arrow when the door is closed, "Close" with a down arrow when it's open.
Main screen with the same information as the widget, and a settings gear in the top right.
Setup screen shown on first launch, and reachable again from the gear icon.
Encrypted credential storage: the API key and console ID are kept in EncryptedSharedPreferences on the device and are never compiled into the APK.
Background battery exemption prompt, so Android doesn't stop the app from checking the door after a command.
Error messages on the widget, so connection problems can be read without a computer.
Requirements
An Android phone running Android 8.0 (API 26) or newer. Developed and tested on a Samsung running Android 16.
A UniFi Dream Machine Pro (UDM Pro) with UniFi Protect 7.4 or newer.
A UniFi USL-Relay configured as a Garage Door with a 1-second pulse.
A UniFi All-in-One Sensor on the garage door, showing open/closed in Protect.
A Ubiquiti Site Manager API key, created at unifi.ui.com under Settings → API Keys.
Android Studio (Ladybug or newer) with JDK 17 or newer.
Setup (on the phone)
Install the APK and open UniFi Garage.
On the setup screen, enter:
Site Manager API key: the key created at unifi.ui.com.
UDM Pro Console ID: the id value for your UDM Pro from the /v1/hosts response. It includes a colon and trailing digits, so copy the whole value.
Relay name: the name of the USL-Relay in Protect (default Garage Door).
Sensor name: the name of the All-in-One Sensor in Protect (default Garage Door Sensor).
Tap Save. The main screen opens.
Tap Allow unrestricted battery and choose Allow or Unrestricted for the app. This stops Samsung's battery management from blocking background checks.
Long-press the home screen, open the widget picker, and add UniFi Garage (3×1).

To find the console ID, run this with your Site Manager key and copy the id for the UDM Pro:

curl -H "X-API-KEY: YOUR_SITE_MANAGER_KEY" https://api.ui.com/v1/hosts

Don't share the API key or console ID publicly.

Building from source
Clone or unzip the project and open the ProtectWidget folder in Android Studio.
Wait for Gradle to sync.
Choose Build → Build APK(s). The debug APK is written to app/build/outputs/apk/debug/.
Install it on your phone, with USB debugging turned on, using Run or by copying the APK over.
Project layout
app/src/main/
├── AndroidManifest.xml
├── java/com/example/protectwidget/
│   ├── MainActivity.kt          Main screen: status, open/close button, gear icon
│   ├── SettingsActivity.kt      Setup and settings screen, battery prompt
│   ├── GarageWidgetProvider.kt  Home-screen widget: status, button, background polling
│   ├── ProtectClient.kt         HTTP calls to the Cloud Connector (sensors, relays)
│   └── Settings.kt              Encrypted storage for API key, console ID, names
└── res/
    ├── drawable/                Gradient background, icons (ic_garage, ic_open, ic_close), widget background
    ├── layout/                  activity_main, activity_settings, widget_garage
    ├── mipmap-*/                App icon (legacy PNGs and adaptive foreground)
    ├── mipmap-anydpi-v26/       Adaptive icon definitions
    ├── values/                  Strings, themes
    └── xml/garage_widget_info.xml   Widget size and refresh settings
How it works
Status: the app calls GET /sensors through the Cloud Connector and reads the sensor's isOpened flag. The sensor is used rather than the relay, because the relay only shows that a pulse was sent, not where the door is.
Opening or closing: the app finds the relay by name, then sends a 1000 ms momentary activation to its first output.
After a command: the app waits about 10 seconds for the door to move, then reads the sensor. If the read fails or returns Unknown, it retries.
Widget refresh: the widget refreshes about every 30 minutes, as Android allows, and also whenever you tap it or the app.
Network: before each request, the app waits for Android to report a working internet connection. This avoids failures right after switching between Wi-Fi and cellular.
Permissions
Permission	Why
INTERNET	Calls the Ubiquiti cloud
ACCESS_NETWORK_STATE	Checks whether the network is ready before a request
REQUEST_IGNORE_BATTERY_OPTIMIZATIONS	Lets the app run background checks after a command
Known limitations
Widget updates are slow. Android limits how often a widget can refresh on its own, so the status can be up to about 30 minutes old. Tapping the widget refreshes it immediately.
Relay control depends on the cloud API. Some USL-Relay outputs are not fully exposed to the Protect API. If activation fails with an HTTP error, check the relay's output in Protect and the endpoint path in ProtectClient.kt.
Endpoint paths should be verified. The relay list, activation, and sensor paths follow Ubiquiti's documentation as summarised during development. Check them against the current Protect API docs before relying on the app.
No confirmation before opening. Tapping the button sends the command immediately.
Not for Google Play. The battery exemption permission is restricted on Google Play, so the app is intended to be installed as an APK.
One garage door. The app is set up for a single relay and sensor pair.
Troubleshooting
Message	Likely cause
HTTP 401	The API key is wrong, or it's a Protect key instead of a Site Manager key. Create a new Site Manager key and re-enter it.
HTTP 403 ... host not found	The console ID is wrong. Use the id value from /v1/hosts, including the colon and trailing digits.
HTTP 403 on activate	The key can read but not control devices, or the relay can't be controlled through the cloud.
UnknownHostException	The phone can't resolve api.ui.com. Check the connection, any VPN, and Private DNS.
Status stuck on Unknown	The sensor read failed or returned no state. Check the sensor name and whether the sensor reports open/closed in Protect.

To see detailed logs, connect the phone to Android Studio and filter Logcat for GarageWidget. The log shows each request's URL, the HTTP response code, and any exception.

Security notes
The API key is stored only in encrypted storage on the device. It is never written to source code or the APK.
The app sends the key only to api.ui.com over HTTPS.
Requests are logged with URL and status code, but the key is never logged.
Don't commit a file containing a real API key or console ID to version control.
Credits

An Android app and home-screen widget that shows the open/closed state of a garage door and opens or closes it with one tap. It talks to a UniFi Protect system through the Ubiquiti Site Manager Cloud Connector, so it works from Wi-Fi or cellular without opening ports on your network.

The garage door is controlled by a UniFi USL-Relay and its state is read from a UniFi All-in-One Sensor on the door.

Features
Home-screen widget (3×1) showing the door's state (Open, Closed, or Unknown) with a button that sends the command.
Button changes with state: "Open" with an up arrow when the door is closed, "Close" with a down arrow when it's open.
Main screen with the same information as the widget, and a settings gear in the top right.
Setup screen shown on first launch, and reachable again from the gear icon.
Encrypted credential storage: the API key and console ID are kept in EncryptedSharedPreferences on the device and are never compiled into the APK.
Background battery exemption prompt, so Android doesn't stop the app from checking the door after a command.
Error messages on the widget, so connection problems can be read without a computer.
Requirements
An Android phone running Android 8.0 (API 26) or newer. Developed and tested on a Samsung running Android 16.
A UniFi Dream Machine Pro (UDM Pro) with UniFi Protect 7.4 or newer.
A UniFi USL-Relay configured as a Garage Door with a 1-second pulse.
A UniFi All-in-One Sensor on the garage door, showing open/closed in Protect.
A Ubiquiti Site Manager API key, created at unifi.ui.com under Settings → API Keys.
Android Studio (Ladybug or newer) with JDK 17 or newer.
Setup (on the phone)
Install the APK and open UniFi Garage.
On the setup screen, enter:
Site Manager API key: the key created at unifi.ui.com.
UDM Pro Console ID: the id value for your UDM Pro from the /v1/hosts response. It includes a colon and trailing digits, so copy the whole value.
Relay name: the name of the USL-Relay in Protect (default Garage Door).
Sensor name: the name of the All-in-One Sensor in Protect (default Garage Door Sensor).
Tap Save. The main screen opens.
Tap Allow unrestricted battery and choose Allow or Unrestricted for the app. This stops Samsung's battery management from blocking background checks.
Long-press the home screen, open the widget picker, and add UniFi Garage (3×1).

To find the console ID, run this with your Site Manager key and copy the id for the UDM Pro:

curl -H "X-API-KEY: YOUR_SITE_MANAGER_KEY" https://api.ui.com/v1/hosts

Don't share the API key or console ID publicly.

Building from source
Clone or unzip the project and open the ProtectWidget folder in Android Studio.
Wait for Gradle to sync.
Choose Build → Build APK(s). The debug APK is written to app/build/outputs/apk/debug/.
Install it on your phone, with USB debugging turned on, using Run or by copying the APK over.
Project layout
app/src/main/
├── AndroidManifest.xml
├── java/com/example/protectwidget/
│   ├── MainActivity.kt          Main screen: status, open/close button, gear icon
│   ├── SettingsActivity.kt      Setup and settings screen, battery prompt
│   ├── GarageWidgetProvider.kt  Home-screen widget: status, button, background polling
│   ├── ProtectClient.kt         HTTP calls to the Cloud Connector (sensors, relays)
│   └── Settings.kt              Encrypted storage for API key, console ID, names
└── res/
    ├── drawable/                Gradient background, icons (ic_garage, ic_open, ic_close), widget background
    ├── layout/                  activity_main, activity_settings, widget_garage
    ├── mipmap-*/                App icon (legacy PNGs and adaptive foreground)
    ├── mipmap-anydpi-v26/       Adaptive icon definitions
    ├── values/                  Strings, themes
    └── xml/garage_widget_info.xml   Widget size and refresh settings
How it works
Status: the app calls GET /sensors through the Cloud Connector and reads the sensor's isOpened flag. The sensor is used rather than the relay, because the relay only shows that a pulse was sent, not where the door is.
Opening or closing: the app finds the relay by name, then sends a 1000 ms momentary activation to its first output.
After a command: the app waits about 10 seconds for the door to move, then reads the sensor. If the read fails or returns Unknown, it retries.
Widget refresh: the widget refreshes about every 30 minutes, as Android allows, and also whenever you tap it or the app.
Network: before each request, the app waits for Android to report a working internet connection. This avoids failures right after switching between Wi-Fi and cellular.
Permissions
Permission	Why
INTERNET	Calls the Ubiquiti cloud
ACCESS_NETWORK_STATE	Checks whether the network is ready before a request
REQUEST_IGNORE_BATTERY_OPTIMIZATIONS	Lets the app run background checks after a command
Known limitations
Widget updates are slow. Android limits how often a widget can refresh on its own, so the status can be up to about 30 minutes old. Tapping the widget refreshes it immediately.
Relay control depends on the cloud API. Some USL-Relay outputs are not fully exposed to the Protect API. If activation fails with an HTTP error, check the relay's output in Protect and the endpoint path in ProtectClient.kt.
Endpoint paths should be verified. The relay list, activation, and sensor paths follow Ubiquiti's documentation as summarised during development. Check them against the current Protect API docs before relying on the app.
No confirmation before opening. Tapping the button sends the command immediately.
Not for Google Play. The battery exemption permission is restricted on Google Play, so the app is intended to be installed as an APK.
One garage door. The app is set up for a single relay and sensor pair.
Troubleshooting
Message	Likely cause
HTTP 401	The API key is wrong, or it's a Protect key instead of a Site Manager key. Create a new Site Manager key and re-enter it.
HTTP 403 ... host not found	The console ID is wrong. Use the id value from /v1/hosts, including the colon and trailing digits.
HTTP 403 on activate	The key can read but not control devices, or the relay can't be controlled through the cloud.
UnknownHostException	The phone can't resolve api.ui.com. Check the connection, any VPN, and Private DNS.
Status stuck on Unknown	The sensor read failed or returned no state. Check the sensor name and whether the sensor reports open/closed in Protect.

To see detailed logs, connect the phone to Android Studio and filter Logcat for GarageWidget. The log shows each request's URL, the HTTP response code, and any exception.

Security notes
The API key is stored only in encrypted storage on the device. It is never written to source code or the APK.
The app sends the key only to api.ui.com over HTTPS.
Requests are logged with URL and status code, but the key is never logged.
Don't commit a file containing a real API key or console ID to version control.
Credits

Garage and arrow icons are custom vector drawings. The app icon was generated from a custom design.
