CREATE TABLE users (
    id INT PRIMARY KEY,
    username VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL
);

CREATE TABLE app_user (
    id INT PRIMARY KEY,
    username VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL
);

CREATE TABLE app_user_roles (
    id INT PRIMARY KEY,
    user_id INT,
    role VARCHAR(255) NOT NULL,
    FOREIGN KEY (user_id) REFERENCES app_user(id)
);

CREATE TABLE refresh_tokens (
    id INT PRIMARY KEY,
    user_id INT,
    token VARCHAR(255) NOT NULL,
    expiration_date DATE NOT NULL,
    FOREIGN KEY (user_id) REFERENCES app_user(id)
);
