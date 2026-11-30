"use client";

import { useCallback, useEffect, useState } from "react";
import { authClient } from "@/lib/auth-client";
import { apiFetch } from "@/lib/api";
import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Badge } from "@/components/ui/badge";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import type {
  BudgetMandate,
  Claim,
  FlowableTask,
  MandateLedger,
  PurchaseOrder,
} from "@neo/shared-types";

const FLOWABLE_URL =
  process.env.NEXT_PUBLIC_FLOWABLE_URL ?? "http://localhost:8080";
const CLAIMS_URL = process.env.NEXT_PUBLIC_CLAIMS_URL ?? "http://localhost:8081";
const MANDATE_URL = process.env.NEXT_PUBLIC_MANDATE_URL ?? "http://localhost:8082";
const PROCUREMENT_URL =
  process.env.NEXT_PUBLIC_PROCUREMENT_URL ?? "http://localhost:8083";

export default function DashboardPage() {
  const { data: session, isPending } = authClient.useSession();

  if (isPending) {
    return (
      <div className="flex min-h-screen items-center justify-center text-sm text-muted-foreground">
        Loading session...
      </div>
    );
  }

  if (!session) {
    return <SignIn />;
  }

  return <Dashboard email={session.user.email} />;
}

function SignIn() {
  const [email, setEmail] = useState("finance@neo.local");
  const [password, setPassword] = useState("Password123!");
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const submit = async (event: React.FormEvent) => {
    event.preventDefault();
    setError(null);
    setLoading(true);
    const { error } = await authClient.signIn.email({ email, password });
    setLoading(false);
    if (error) {
      setError(error.message ?? "Sign in failed");
    }
  };

  return (
    <main className="flex min-h-screen items-center justify-center p-6">
      <Card className="w-full max-w-md">
        <CardHeader>
          <CardTitle>NEO Workflow Platform</CardTitle>
          <CardDescription>Sign in with a Better Auth account</CardDescription>
        </CardHeader>
        <CardContent>
          <form onSubmit={submit} className="space-y-4">
            <div className="space-y-2">
              <Label htmlFor="email">Email</Label>
              <Input
                id="email"
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                required
              />
            </div>
            <div className="space-y-2">
              <Label htmlFor="password">Password</Label>
              <Input
                id="password"
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
              />
            </div>
            {error ? <p className="text-sm text-destructive">{error}</p> : null}
            <Button type="submit" className="w-full" disabled={loading}>
              {loading ? "Signing in..." : "Sign in"}
            </Button>
          </form>

          <div className="mt-6 rounded-md bg-muted p-3 text-xs text-muted-foreground">
            <p className="mb-1 font-medium">Seeded accounts</p>
            <p>employee@neo.local — ROLE_EMPLOYEE</p>
            <p>finance@neo.local — ROLE_FINANCE_APPROVER</p>
            <p>director@neo.local — ROLE_DIRECTOR</p>
            <p className="mt-1">Password: Password123!</p>
          </div>
        </CardContent>
      </Card>
    </main>
  );
}

function Dashboard({ email }: { email: string }) {
  const [refreshKey, setRefreshKey] = useState(0);
  const refresh = useCallback(() => setRefreshKey((key) => key + 1), []);

  const signOut = async () => {
    await authClient.signOut();
  };

  return (
    <main className="min-h-screen p-6">
      <div className="mx-auto max-w-6xl space-y-6">
        <header className="flex items-center justify-between">
          <div>
            <h1 className="text-2xl font-bold">Unified Operations</h1>
            <p className="text-sm text-muted-foreground">Signed in as {email}</p>
          </div>
          <Button variant="outline" onClick={signOut}>
            Sign out
          </Button>
        </header>

        <Tabs defaultValue="inbox" className="w-full">
          <TabsList>
            <TabsTrigger value="inbox">Unified Inbox</TabsTrigger>
            <TabsTrigger value="claims">Claims</TabsTrigger>
            <TabsTrigger value="mandates">Mandates</TabsTrigger>
            <TabsTrigger value="procurement">Procurement</TabsTrigger>
          </TabsList>

          <TabsContent value="inbox">
            <InboxTab refreshKey={refreshKey} email={email} />
          </TabsContent>
          <TabsContent value="claims">
            <ClaimsTab refreshKey={refreshKey} onChanged={refresh} />
          </TabsContent>
          <TabsContent value="mandates">
            <MandatesTab refreshKey={refreshKey} />
          </TabsContent>
          <TabsContent value="procurement">
            <ProcurementTab refreshKey={refreshKey} />
          </TabsContent>
        </Tabs>
      </div>
    </main>
  );
}

function InboxTab({ refreshKey, email }: { refreshKey: number; email: string }) {
  const [tasks, setTasks] = useState<FlowableTask[]>([]);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const data = await apiFetch<FlowableTask[]>(
        `${FLOWABLE_URL}/api/v1/workflows/tasks?candidateGroup=ROLE_FINANCE_APPROVER`,
      );
      setTasks(data);
      setError(null);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to load tasks");
    }
  }, []);

  useEffect(() => {
    load();
  }, [load, refreshKey]);

  const decide = async (taskId: string, approved: boolean) => {
    try {
      await apiFetch<void>(`${FLOWABLE_URL}/api/v1/workflows/tasks/${taskId}/complete`, {
        method: "POST",
        body: JSON.stringify({ approved, comments: "", decidedBy: email }),
      });
      await load();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to complete task");
    }
  };

  return (
    <Card>
      <CardHeader>
        <CardTitle>Finance Approvals</CardTitle>
        <CardDescription>
          User tasks assigned to the ROLE_FINANCE_APPROVER candidate group.
        </CardDescription>
      </CardHeader>
      <CardContent>
        {error ? <p className="mb-3 text-sm text-destructive">{error}</p> : null}
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Task</TableHead>
              <TableHead>Key</TableHead>
              <TableHead>Tenant</TableHead>
              <TableHead className="text-right">Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {tasks.length === 0 ? (
              <TableRow>
                <TableCell colSpan={4} className="text-muted-foreground">
                  No pending tasks.
                </TableCell>
              </TableRow>
            ) : (
              tasks.map((task) => (
                <TableRow key={task.id}>
                  <TableCell>{task.name}</TableCell>
                  <TableCell>{task.taskDefinitionKey}</TableCell>
                  <TableCell>{task.tenantId}</TableCell>
                  <TableCell className="text-right space-x-2">
                    <Button size="sm" onClick={() => decide(task.id, true)}>
                      Approve
                    </Button>
                    <Button
                      size="sm"
                      variant="destructive"
                      onClick={() => decide(task.id, false)}
                    >
                      Reject
                    </Button>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </CardContent>
    </Card>
  );
}

function ClaimsTab({
  refreshKey,
  onChanged,
}: {
  refreshKey: number;
  onChanged: () => void;
}) {
  const [claims, setClaims] = useState<Claim[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [form, setForm] = useState({
    claimCode: "CLM-1001",
    title: "Laptop replacement",
    department: "ENGINEERING",
    amount: "1500.00",
    requesterEmail: "employee@neo.local",
  });

  const load = useCallback(async () => {
    try {
      const data = await apiFetch<Claim[]>(`${CLAIMS_URL}/api/claims`);
      setClaims(data);
      setError(null);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to load claims");
    }
  }, []);

  useEffect(() => {
    load();
  }, [load, refreshKey]);

  const submit = async (event: React.FormEvent) => {
    event.preventDefault();
    try {
      await apiFetch<Claim>(`${CLAIMS_URL}/api/claims`, {
        method: "POST",
        body: JSON.stringify({ ...form, amount: Number(form.amount) }),
      });
      setForm((prev) => ({
        ...prev,
        claimCode: `CLM-${Math.floor(1000 + Math.random() * 9000)}`,
      }));
      onChanged();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to submit claim");
    }
  };

  return (
    <div className="grid gap-6 lg:grid-cols-2">
      <Card>
        <CardHeader>
          <CardTitle>Submit Claim</CardTitle>
          <CardDescription>Starts the cross-app procurement flow.</CardDescription>
        </CardHeader>
        <CardContent>
          <form onSubmit={submit} className="space-y-3">
            <div className="grid grid-cols-2 gap-3">
              <div className="space-y-1">
                <Label htmlFor="claimCode">Claim code</Label>
                <Input
                  id="claimCode"
                  value={form.claimCode}
                  onChange={(e) => setForm({ ...form, claimCode: e.target.value })}
                  required
                />
              </div>
              <div className="space-y-1">
                <Label htmlFor="department">Department</Label>
                <Input
                  id="department"
                  value={form.department}
                  onChange={(e) => setForm({ ...form, department: e.target.value })}
                  required
                />
              </div>
            </div>
            <div className="space-y-1">
              <Label htmlFor="title">Title</Label>
              <Input
                id="title"
                value={form.title}
                onChange={(e) => setForm({ ...form, title: e.target.value })}
                required
              />
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div className="space-y-1">
                <Label htmlFor="amount">Amount</Label>
                <Input
                  id="amount"
                  type="number"
                  step="0.01"
                  value={form.amount}
                  onChange={(e) => setForm({ ...form, amount: e.target.value })}
                  required
                />
              </div>
              <div className="space-y-1">
                <Label htmlFor="requesterEmail">Requester</Label>
                <Input
                  id="requesterEmail"
                  type="email"
                  value={form.requesterEmail}
                  onChange={(e) =>
                    setForm({ ...form, requesterEmail: e.target.value })
                  }
                  required
                />
              </div>
            </div>
            <Button type="submit">Submit Claim</Button>
          </form>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>Claims</CardTitle>
        </CardHeader>
        <CardContent>
          {error ? (
            <p className="mb-3 text-sm text-destructive">{error}</p>
          ) : null}
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Code</TableHead>
                <TableHead>Amount</TableHead>
                <TableHead>Status</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {claims.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={3} className="text-muted-foreground">
                    No claims yet.
                  </TableCell>
                </TableRow>
              ) : (
                claims.map((claim) => (
                  <TableRow key={claim.id}>
                    <TableCell>{claim.claimCode}</TableCell>
                    <TableCell>{claim.amount}</TableCell>
                    <TableCell>
                      <Badge variant="outline">{claim.status}</Badge>
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </CardContent>
      </Card>
    </div>
  );
}

function MandatesTab({ refreshKey }: { refreshKey: number }) {
  const [mandates, setMandates] = useState<BudgetMandate[]>([]);
  const [ledgers, setLedgers] = useState<MandateLedger[]>([]);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const data = await apiFetch<{
        mandates: BudgetMandate[];
        ledgers: MandateLedger[];
      }>(`${MANDATE_URL}/api/mandates`);
      setMandates(data.mandates);
      setLedgers(data.ledgers);
      setError(null);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to load mandates");
    }
  }, []);

  useEffect(() => {
    load();
  }, [load, refreshKey]);

  return (
    <Card>
      <CardHeader>
        <CardTitle>Budget Mandates</CardTitle>
        <CardDescription>Available balances and ledger entries.</CardDescription>
      </CardHeader>
      <CardContent>
        {error ? <p className="mb-3 text-sm text-destructive">{error}</p> : null}
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Department</TableHead>
              <TableHead>Available</TableHead>
              <TableHead>Locked</TableHead>
              <TableHead>Status</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {mandates.map((mandate) => (
              <TableRow key={mandate.id}>
                <TableCell>{mandate.department}</TableCell>
                <TableCell>{mandate.availableBalance}</TableCell>
                <TableCell>{mandate.lockedAmount}</TableCell>
                <TableCell>
                  <Badge variant="outline">{mandate.status}</Badge>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>

        <h3 className="mt-6 mb-2 font-medium">Mandate Ledger</h3>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Business Key</TableHead>
              <TableHead>Amount</TableHead>
              <TableHead>Mandate Ref</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {ledgers.length === 0 ? (
              <TableRow>
                <TableCell colSpan={3} className="text-muted-foreground">
                  No ledger entries yet.
                </TableCell>
              </TableRow>
            ) : (
              ledgers.map((ledger) => (
                <TableRow key={ledger.id}>
                  <TableCell>{ledger.businessKey}</TableCell>
                  <TableCell>{ledger.amount}</TableCell>
                  <TableCell>{ledger.mandateRef}</TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </CardContent>
    </Card>
  );
}

function ProcurementTab({ refreshKey }: { refreshKey: number }) {
  const [orders, setOrders] = useState<PurchaseOrder[]>([]);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const data = await apiFetch<PurchaseOrder[]>(
        `${PROCUREMENT_URL}/api/purchase-orders`,
      );
      setOrders(data);
      setError(null);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to load orders");
    }
  }, []);

  useEffect(() => {
    load();
  }, [load, refreshKey]);

  return (
    <Card>
      <CardHeader>
        <CardTitle>Purchase Orders</CardTitle>
        <CardDescription>Generated POs from the procurement worker.</CardDescription>
      </CardHeader>
      <CardContent>
        {error ? <p className="mb-3 text-sm text-destructive">{error}</p> : null}
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>PO Number</TableHead>
              <TableHead>Claim Code</TableHead>
              <TableHead>Vendor</TableHead>
              <TableHead>Amount</TableHead>
              <TableHead>Status</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {orders.length === 0 ? (
              <TableRow>
                <TableCell colSpan={5} className="text-muted-foreground">
                  No purchase orders yet.
                </TableCell>
              </TableRow>
            ) : (
              orders.map((order) => (
                <TableRow key={order.id}>
                  <TableCell>{order.poNumber}</TableCell>
                  <TableCell>{order.claimCode}</TableCell>
                  <TableCell>{order.vendorName}</TableCell>
                  <TableCell>{order.amount}</TableCell>
                  <TableCell>
                    <Badge variant="outline">{order.status}</Badge>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </CardContent>
    </Card>
  );
}
