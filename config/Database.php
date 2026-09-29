<?php
class Database {
    private static $conn     = null;

    public static function getConnection() {
        if (self::$conn === null) {
            $host     = $_SERVER['DB_HOST']     ?? getenv('DB_HOST')     ?: "127.0.0.1";
            $db_name  = $_SERVER['DB_NAME']     ?? getenv('DB_NAME')     ?: "from_ai";
            $username = $_SERVER['DB_USER']     ?? getenv('DB_USER')     ?: "root";
            $password = $_SERVER['DB_PASS']     ?? $_SERVER['DB_PASSWORD'] ?? getenv('DB_PASS') ?? getenv('DB_PASSWORD');
            if ($password === null || $password === false) {
                $password = "";
            }

            try {
                $dsn = "mysql:host={$host};dbname={$db_name};charset=utf8mb4";
                self::$conn = new PDO($dsn, $username, $password, [
                    PDO::ATTR_ERRMODE            => PDO::ERRMODE_EXCEPTION,
                    PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
                    PDO::ATTR_EMULATE_PREPARES   => false
                ]);
            } catch (PDOException $e) {
                die("Error de conexión a la base de datos: " . $e->getMessage());
            }
        }
        return self::$conn;
    }
}