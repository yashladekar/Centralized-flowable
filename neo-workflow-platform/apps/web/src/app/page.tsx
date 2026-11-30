import Link from "next/link";

export default function Home() {
  return (
    <main className="flex min-h-screen flex-col items-center justify-center gap-6 p-8">
      <h1 className="text-3xl font-bold">NEO Workflow Platform</h1>
      <p className="text-muted-foreground">
        Centralized Flowable engine with a Better Auth unified inbox.
      </p>
      <Link href="/dashboard" className="text-primary underline underline-offset-4">
        Open Dashboard
      </Link>
    </main>
  );
}
