import { getMigrations } from "better-auth/db/migration";
import { auth } from "./auth";

export async function runMigrations() {
  const { runMigrations } = await getMigrations(auth.options);
  await runMigrations();
}
