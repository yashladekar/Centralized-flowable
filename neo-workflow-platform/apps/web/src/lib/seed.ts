import { auth } from "./auth";
import { pool } from "./db";

const SEED_USERS = [
  {
    email: "employee@neo.local",
    password: "Password123!",
    name: "Employee",
    role: "ROLE_EMPLOYEE",
    department: "ENGINEERING",
  },
  {
    email: "finance@neo.local",
    password: "Password123!",
    name: "Finance Approver",
    role: "ROLE_FINANCE_APPROVER",
    department: "FINANCE",
  },
  {
    email: "director@neo.local",
    password: "Password123!",
    name: "Director",
    role: "ROLE_DIRECTOR",
    department: "EXECUTIVE",
  },
];

export async function seedUsers() {
  for (const seed of SEED_USERS) {
    try {
      await auth.api.signUpEmail({
        body: {
          email: seed.email,
          password: seed.password,
          name: seed.name,
        },
      });
    } catch {
      // User already exists; seeding is idempotent.
    }

    await pool.execute(
      "UPDATE `user` SET `role` = ?, `department` = ? WHERE `email` = ?",
      [seed.role, seed.department, seed.email],
    );
  }
}
