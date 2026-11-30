export interface SessionUser {
  id: string;
  email: string;
  name?: string;
  role: string;
  department: string;
}

export interface FlowableTask {
  id: string;
  name: string;
  taskDefinitionKey: string;
  assignee: string | null;
  processInstanceId: string;
  tenantId: string;
  createTime: string;
}

export interface StartProcessRequest {
  processKey: string;
  tenantId: string;
  businessKey: string;
  variables: Record<string, unknown>;
}

export interface CompleteTaskRequest {
  approved: boolean;
  comments: string;
  decidedBy: string;
}

export interface ExternalWorkerJob {
  id: string;
  elementId: string;
  elementName: string;
  processInstanceId: string;
  tenantId: string;
  retries: number;
  lockOwner: string | null;
  lockExpirationTime: string | null;
  createTime: string;
}

export interface HistoricActivity {
  activityId: string;
  activityName: string;
  activityType: string;
  startTime: string | null;
  endTime: string | null;
  assignee: string | null;
  taskId: string | null;
}

export interface ProcessStatusResponse {
  businessKey: string;
  processInstanceId: string;
  processDefinitionId: string;
  processDefinitionKey: string;
  status: "RUNNING" | "COMPLETED";
  ended: boolean;
  activeActivityIds: string[];
  activeExternalJobs: ExternalWorkerJob[];
  history: HistoricActivity[];
}

export interface Claim {
  id: number;
  claimCode: string;
  title: string;
  department: string;
  amount: number;
  status: string;
  poNumber: string | null;
  requesterEmail: string;
  workflowInstanceId: string | null;
}

export interface BudgetMandate {
  id: number;
  department: string;
  availableBalance: number;
  lockedAmount: number;
  status: string;
}

export interface MandateLedger {
  id: number;
  businessKey: string;
  amount: number;
  mandateRef: string;
}

export interface PurchaseOrder {
  id: number;
  poNumber: string;
  claimCode: string;
  mandateRef: string | null;
  amount: number;
  vendorName: string;
  status: string;
}
