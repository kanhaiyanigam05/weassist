CREATE TABLE users
(
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    username   VARCHAR(50)  NOT NULL,
    password   VARCHAR(255) NOT NULL, -- store hashed passwords
    email      VARCHAR(100),
    is_admin   BOOLEAN   DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);
CREATE TABLE chats
(
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);
CREATE TABLE chat_participants
(
    chat_id   BIGINT NOT NULL,
    user_id   BIGINT NOT NULL,
    joined_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (chat_id, user_id),
    FOREIGN KEY (chat_id) REFERENCES chats (id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);
CREATE TABLE messages
(
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    chat_id    BIGINT NOT NULL,
    sender_id  BIGINT NOT NULL,
    message    TEXT   NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (chat_id) REFERENCES chats (id) ON DELETE CASCADE,
    FOREIGN KEY (sender_id) REFERENCES users (id) ON DELETE CASCADE
);
CREATE TABLE message_status
(
    message_id BIGINT NOT NULL,
    user_id    BIGINT NOT NULL,
    status     ENUM('sent', 'delivered', 'read') DEFAULT 'sent',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (message_id, user_id),
    FOREIGN KEY (message_id) REFERENCES messages (id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);
CREATE TABLE IF NOT EXISTS notifications
(
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    type VARCHAR(64) NOT NULL,
    title VARCHAR(255) NOT NULL,
    message TEXT NOT NULL,
    chat_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    read_flag BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS tickets
(
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ticket_number VARCHAR(64),
    subject VARCHAR(255),
    message TEXT,
    user_id BIGINT,
    status BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP
);

ALTER TABLE chats ADD COLUMN is_private BOOLEAN DEFAULT FALSE;
ALTER TABLE chats ADD COLUMN chat_key VARCHAR(100) UNIQUE;

-- jpackage --type exe --name ChatApp --input target --main-jar ChatApp-1.0-SNAPSHOT.jar --main-class egss.chatapp.Main --icon src/main/resources/images/icon.ico
-- jpackage --type msi --name ChatApp --input target --main-jar ChatApp-1.0.jar --main-class egss.chatapp.Main --icon src\main\resources\images\icon.ico --runtime-image "C:\Program Files\Java\jdk-21" --win-menu --win-shortcut --win-dir-chooser