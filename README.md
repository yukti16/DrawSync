# DrawSync – LAN Collaborative Whiteboard

DrawSync is a Java Swing-based collaborative whiteboard application that allows multiple users to draw and collaborate in real time over a Local Area Network (LAN).

## Features

- **Multiple Drawing Tools:** Pencil, Line, Rectangle, Circle and Eraser.
- **Real-Time Synchronization:** Drawing operations are shared between connected users.
- **Multi-User Collaboration:** Multiple users can work on the same whiteboard.
- **Clear Board:** Clear the whiteboard for all connected users.
- **Host and Join:** Create a session or join an existing session using an IP address.
- **Multithreaded Communication:** Supports client-server communication using multiple threads.

## Technologies Used

- Java
- Java Swing
- Java AWT
- Socket Programming (TCP)
- Multithreading
- Maven

## Project Structure

```text
DrawSync/
├── src/
│   └── main/
│       ├── java/com/drawsync/
│       │   ├── DrawSync.java
│       │   └── NetworkManager.java
│       └── resources/
│           ├── app-icon.png
│           └── logo.png
├── installer/
│   └── DrawSync-1.0.exe
├── pom.xml
└── README.md
```

## Getting Started

### Prerequisites

- Java Development Kit (JDK)
- Apache Maven
- Windows operating system

### Run from Source

1. Clone the repository:

```bash
git clone https://github.com/yukti16/DrawSync.git
```

2. Navigate to the project directory:

```bash
cd DrawSync
```

3. Build the project:

```bash
mvn clean package
```

4. Run the generated JAR file from the `target` directory.

## How to Use

1. Launch DrawSync.
2. Click **Host** to start a whiteboard session.
3. Share your host computer's LAN IP address with other users.
4. Other users click **Join** and enter the host IP address.
5. Select a drawing tool and start collaborating.
6. Use **Clear Board** to clear the shared whiteboard.

**Note:** All users should be connected to the same local network. The application uses TCP communication on port `5000`. Firewall permissions may be required.

## Download

A Windows installer is available in the [`installer`](installer/) folder:

[Download DrawSync-1.0.exe](installer/DrawSync-1.0.exe)

## Author

**Yukti Agarwal**

GitHub: [@yukti16](https://github.com/yukti16)

---

Built with Java for real-time collaborative drawing over LAN.
