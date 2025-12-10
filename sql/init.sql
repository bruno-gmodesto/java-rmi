-- Script de inicializacao do banco de dados para o Chat RMI
-- Execute este script no MySQL antes de iniciar o servidor

-- Criar o banco de dados
CREATE DATABASE IF NOT EXISTS chat_rmi;

-- Usar o banco de dados
USE chat_rmi;

-- Tabela de usuarios
CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(100) NOT NULL
);

-- Tabela de grupos
CREATE TABLE IF NOT EXISTS groups_chat (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    admin_id INT NOT NULL,
    FOREIGN KEY (admin_id) REFERENCES users(id)
);

-- Tabela de membros dos grupos
CREATE TABLE IF NOT EXISTS group_members (
    id INT AUTO_INCREMENT PRIMARY KEY,
    group_id INT NOT NULL,
    user_id INT NOT NULL,
    role VARCHAR(20) NOT NULL,
    FOREIGN KEY (group_id) REFERENCES groups_chat(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id),
    UNIQUE(group_id, user_id)
);

-- Indices para melhor performance
CREATE INDEX idx_group_members_group ON group_members(group_id);
CREATE INDEX idx_group_members_user ON group_members(user_id);
