import { createPool } from "mysql2/promise";

export const pool = createPool({
  host: process.env.DATABASE_HOST ?? "localhost",
  port: Number(process.env.DATABASE_PORT ?? 3306),
  user: process.env.DATABASE_USER ?? "root",
  password: process.env.DATABASE_PASSWORD ?? "root",
  database: process.env.AUTH_DATABASE ?? "neo_auth_db",
  waitForConnections: true,
  connectionLimit: 10,
  timezone: "Z",
});
