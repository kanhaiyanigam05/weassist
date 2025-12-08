# WeAssist

<div align="center">
  <img src="https://img.shields.io/badge/Java-21-orange?style=for-the-badge&logo=java" alt="Java 21">
  <img src="https://img.shields.io/badge/JavaFX-21-blue?style=for-the-badge&logo=java" alt="JavaFX">
  <img src="https://img.shields.io/badge/Maven-Project-red?style=for-the-badge&logo=apache-maven" alt="Maven">
  <img src="https://img.shields.io/badge/Status-Active-success?style=for-the-badge" alt="Status">
</div>

## 📋 Overview

**WeAssist** is a comprehensive desktop application built with JavaFX that provides an integrated communication and assistance platform. The application offers a modern, intuitive interface for managing messages, appointments, tickets, notifications, and user interactions with seamless integration capabilities.

## ✨ Features

### Core Functionality
- 🔐 **Authentication Service** - Secure user authentication and authorization with Google OAuth integration
- 💬 **Chat Service** - Real-time messaging and chat functionality
- 📧 **Message Service** - Comprehensive message management system
- 🎫 **Ticket Service** - Issue tracking and support ticket management
- 📅 **Appointment Service** - Schedule and manage appointments
- 👥 **User Service** - User profile and account management
- 🔔 **Notification Service** - Real-time notifications and alerts
- 📎 **WhatsApp Integration** - WhatsApp attachment handling and file sharing
- 🎨 **Modern UI** - Slack-style dropdown components and intuitive interface

### Technical Features
- ⚡ **Auto-update Mechanism** - Built-in updater for seamless application updates
- 🔧 **Modular Architecture** - Clean separation of concerns with dedicated service layers
- 🎨 **Custom UI Components** - Modern, responsive JavaFX components
- 🔒 **Secure Configuration** - Protected configuration management
- 📊 **Utility Helpers** - Comprehensive helper classes for common operations

## 🚀 Getting Started

### Prerequisites

- **Java Development Kit (JDK) 21** or higher
- **Maven 3.6+** for building the project
- **JavaFX 21** (included in dependencies)

### Installation

1. **Clone the repository**
   ```bash
   git clone https://github.com/yourusername/weassist.git
   cd weassist
   ```

2. **Build the project**
   ```bash
   ./mvnw clean install
   ```
   Or on Windows:
   ```cmd
   mvnw.cmd clean install
   ```

3. **Run the application**
   ```bash
   java -jar weassist.jar
   ```

### Configuration

1. **Google OAuth Setup**
   - Place your `client_secret_*.json` file in the project root directory
   - Configure OAuth credentials in Google Cloud Console
   - Enable necessary APIs (Google Calendar, Gmail, etc.)

2. **Application Configuration**
   - Configuration files are located in `src/main/resources`
   - Customize settings as per your requirements

## 🏗️ Project Structure
```
weassist/
├── src/
│ └── main/
│ ├── java/
│ │ └── egss/
│ │ └── weassist/
│ │ ├── Main.java # Application entry point
│ │ ├── WeAssistApplication.java # Main application class
│ │ ├── Updater.java # Auto-update functionality
│ │ ├── config/ # Configuration classes
│ │ ├── services/ # Business logic services
│ │ │ ├── AuthService.java
│ │ │ ├── ChatService.java
│ │ │ ├── MessageService.java
│ │ │ ├── TicketService.java
│ │ │ ├── AppointmentService.java
│ │ │ ├── UserService.java
│ │ │ └── NotificationService.java
│ │ ├── ui/ # UI components
│ │ ├── utils/ # Utility classes
│ │ ├── helpers/ # Helper classes
│ │ └── enums/ # Enumerations
│ └── resources/ # Application resources
├── lib/ # External libraries
├── pom.xml # Maven configuration
└── weassist.jar # Compiled application
```

## 🛠️ Technology Stack

- **Language**: Java 21
- **UI Framework**: JavaFX 21
- **Build Tool**: Maven
- **Authentication**: Google OAuth 2.0
- **Architecture**: MVC Pattern with Service Layer

## 📱 Usage

### Starting the Application
Launch `weassist.jar` or run through your IDE:
```bash
java -jar weassist.jar
```

### Main Features
1. **Authentication**
    - Login with Google OAuth credentials
    - Secure session management

2. **Messaging**
    - Send and receive messages
    - Chat with multiple users
    - File attachments support

3. **Appointments**
    - Create and manage appointments
    - Calendar integration
    - Reminder notifications

4. **Tickets**
    - Create support tickets
    - Track ticket status
    - Priority management

5. **Notifications**
    - Real-time alerts
    - Customizable notification settings

## 🌐 Web Application Variant (Laravel)
A web-based version of WeAssist is available built with **Laravel**, providing the same powerful features accessible through any modern web browser.
### Laravel Version Features
- 🌍 **Cross-platform Access** - Access from any device with a web browser
- 🔐 **Laravel Sanctum Authentication** - Secure API token-based authentication
- 📱 **Responsive Design** - Mobile-friendly interface with Tailwind CSS
- 🚀 **RESTful API** - Well-structured API endpoints for all services
- 💾 **MySQL/PostgreSQL Database** - Robust relational database support
- 📧 **Email Integration** - Laravel Mail for email notifications
- 🔄 **Real-time Updates** - Laravel Echo with WebSockets for live notifications
- 📊 **Admin Dashboard** - Comprehensive admin panel with Laravel Nova/Filament

### Laravel Tech Stack
``` 
- Backend: Laravel 10.x
- Frontend: Vue.js 3 / Livewire
- Database: MySQL 8.0 / PostgreSQL
- CSS Framework: Tailwind CSS
- Real-time: Laravel Echo + Pusher/Socket.io
- Authentication: Laravel Sanctum / Jetstream
- API Documentation: Laravel Scribe
- Testing: PHPUnit, Pest
```

Laravel Installation
``` bash
# Clone the web version repository
git clone https://github.com/yourusername/weassist-laravel.git
cd weassist-laravel

# Install dependencies
composer install
npm install

# Configure environment
cp .env.example .env
php artisan key:generate

# Run migrations
php artisan migrate --seed

# Build assets
npm run build

# Start development server
php artisan serve
```

API Endpoints (Laravel Version)
``` 
POST   /api/auth/login              # User authentication
POST   /api/auth/register           # User registration
GET    /api/users                   # List users
POST   /api/messages                # Send message
GET    /api/messages                # Get messages
POST   /api/tickets                 # Create ticket
GET    /api/tickets                 # List tickets
POST   /api/appointments            # Create appointment
GET    /api/appointments            # List appointments
GET    /api/notifications           # Get notifications
```

## 🤝 Contributing
Contributions are welcome! Please follow these steps:
- Fork the repository
- Create a feature branch (git checkout -b feature/AmazingFeature)
- Commit your changes (git commit -m 'Add some AmazingFeature')
- Push to the branch (git push origin feature/AmazingFeature)
- Open a Pull Request
- Code Style Guidelines
- Follow Java coding conventions
- Write meaningful commit messages
- Add JavaDoc comments for public methods
- Include unit tests for new features
- Maintain code coverage above 80%
## 📝 License
This project is licensed under the MIT License - see the LICENSE file for details.
## 👨‍💻 Development
Building from Source
``` bash
# Clean and compile
./mvnw clean compile

# Run tests
./mvnw test

# Package application
./mvnw package

# Create executable JAR with dependencies
./mvnw clean package shade:shade
```

Running in Development Mode
``` bash
# Using Maven
./mvnw javafx:run

# Using IDE
# Run Main.java from your IDE
```

🐛 Troubleshooting
Common Issues
Issue: JavaFX components not found
``` bash
Solution: Ensure JavaFX 21 is properly configured in your IDE and module-info.java is correct
```

Issue: Google OAuth authentication fails
``` bash
Solution: Verify client_secret_*.json file is in the correct location and OAuth credentials are valid
```

Issue: Application won't start
``` bash
Solution: Check Java version (must be 21+) with: java -version
```

## 📞 Support
For support, please:
- Open an issue on GitHub
- Contact the development team at support@weassist.com
- Check the Wiki for documentation

## 🗺️ Roadmap
- Mobile application (Android/iOS)
- Multi-language support
- Dark mode theme
- Plugin system for extensions
- Advanced analytics dashboard
- Integration with more third-party services
- Voice and video call support
- End-to-end encryption for messages
## 📊 Project Status
- Current Version: 1.0.0
- Status: Active Development
- Last Updated: December 2025

## 🙏 Acknowledgments
- JavaFX community for excellent UI framework
- Google OAuth for secure authentication
- All contributors who have helped shape WeAssist
 
Made with ❤️ by the WeAssist Team  
Website • Documentation • Blog

