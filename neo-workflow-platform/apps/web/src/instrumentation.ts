async function withRetry<T>(
  fn: () => Promise<T>,
  attempts = 12,
  delayMs = 3000,
): Promise<T> {
  let lastError: unknown;
  for (let attempt = 1; attempt <= attempts; attempt++) {
    try {
      return await fn();
    } catch (error) {
      lastError = error;
      console.error(`Bootstrap attempt ${attempt}/${attempts} failed:`, error);
      if (attempt < attempts) {
        await new Promise((resolve) => setTimeout(resolve, delayMs));
      }
    }
  }
  throw lastError;
}

export async function register() {
  if (process.env.NEXT_RUNTIME === "nodejs") {
    await withRetry(async () => {
      const { runMigrations } = await import("./lib/migrate");
      await runMigrations();

      const { seedUsers } = await import("./lib/seed");
      await seedUsers();
    });
  }
}
