import fs from "node:fs";
import path from "node:path";
import process from "node:process";

const root = process.cwd();
const specPath = path.join(root, "docs/api/catalog-import-preview.openapi.yaml");
const outputPath = path.join(root, "packages/api-client/src/generated/catalog-api.ts");
const spec = fs.readFileSync(specPath, "utf8");

const requiredContract = [
  "operationId: previewCatalogImport",
  "operationId: publishCatalogImport",
  "operationId: lookupCatalogBarcode",
  "operationId: login",
  "operationId: getCurrentUser",
  "operationId: logout",
  "operationId: listMyStores",
  "operationId: getMyStore",
  "operationId: listAdminUsers",
  "operationId: createAdminUser",
  "operationId: updateAdminUser",
  "operationId: replaceAdminUserRoles",
  "operationId: listAdminStores",
  "operationId: createAdminStore",
  "operationId: updateAdminStore",
  "operationId: listAdminStoreMemberships",
  "operationId: upsertAdminStoreMembership",
  "operationId: listKphRecords",
  "operationId: createKphRecord",
  "operationId: invalidateKphRecords",
  "operationId: getKphPhoto",
  "CatalogImportPreview:",
  "CatalogPublishResponse:",
  "CatalogLookupResponse:",
  "LoginResponse:",
  "StoreMembership:",
  "KphRecordResponse:",
  "KphInvalidationRequest:"
];
const missing = requiredContract.filter((marker) => !spec.includes(marker));
if (missing.length > 0) {
  throw new Error(`OpenAPI contract is missing generated-client markers: ${missing.join(", ")}`);
}

const generated = `/* eslint-disable */
/**
 * GENERATED FILE. Do not edit by hand.
 * Source: docs/api/catalog-import-preview.openapi.yaml
 * Regenerate with: npm run generate:api-client
 */

export type CatalogBatchStatus = "VALIDATED" | "REJECTED";
export type CatalogRowStatus = "VALID" | "WARNING" | "ERROR";
export type CatalogLookupStatus = "found" | "not-found" | "error";
export type IdentityRole = "EMPLOYEE" | "STORE_MANAGER" | "CATALOG_ADMIN" | "CHAIN_ADMIN";
export type GlobalRole = "CATALOG_ADMIN" | "CHAIN_ADMIN";

export interface CatalogImportRowPreview {
  rowNumber: number;
  status: CatalogRowStatus;
  rawPayload: Record<string, string>;
  normalizedPayload: Record<string, string>;
  messages: string[];
}

export interface CatalogImportPreview {
  batchId: string;
  filename: string;
  checksumSha256: string;
  batchStatus: CatalogBatchStatus;
  rowCount: number;
  errorCount: number;
  warningCount: number;
  batchMessages: string[];
  rows: CatalogImportRowPreview[];
}

export interface CatalogPublishResponse {
  batchId: string;
  catalogVersionId: string;
  versionNumber: number;
  status: "PUBLISHED";
}

export interface CatalogLookupProduct {
  barcode: string;
  skuCode: string;
  productName: string;
  supplierCode: string;
  supplierName: string;
}

export interface CatalogLookupResponse {
  status: CatalogLookupStatus;
  barcode: string;
  product: CatalogLookupProduct | null;
}

export interface StoreMembership {
  storeId: string;
  storeCode: string;
  storeName: string;
  role: "EMPLOYEE" | "STORE_MANAGER";
}

export interface UserResponse {
  id: string;
  username: string;
  displayName: string;
  roles: GlobalRole[];
  memberships: StoreMembership[];
}

export interface LoginResponse {
  user: UserResponse;
  csrfToken: string;
}

export interface AdminUser {
  id: string;
  username: string;
  displayName: string;
  active: boolean;
  roles: Array<"CATALOG_ADMIN" | "CHAIN_ADMIN">;
}

export interface AdminStore {
  id: string;
  storeCode: string;
  storeName: string;
  active: boolean;
}

export interface AdminMembership {
  userId: string;
  username: string;
  displayName: string;
  storeId: string;
  role: "EMPLOYEE" | "STORE_MANAGER";
  active: boolean;
}

export interface CreateUserRequest {
  username: string;
  password: string;
  displayName: string;
  roles: Array<"CATALOG_ADMIN" | "CHAIN_ADMIN">;
}

export interface UpdateUserRequest {
  displayName?: string;
  password?: string;
  active?: boolean;
}

export interface CreateStoreRequest {
  storeCode: string;
  storeName: string;
}

export interface UpdateStoreRequest {
  storeName?: string;
  active?: boolean;
}

export interface MembershipRequest {
  role: "EMPLOYEE" | "STORE_MANAGER";
  active?: boolean;
}

export type KphType = "TPCN" | "TPTS";
export type KphUnit = "EA" | "kg";
export type KphCondition = "NEAR_EXPIRY" | "EXPIRED" | "DAMAGED" | "OTHER";
export type KphResolution = "CANCEL" | "EXCHANGE" | "RETURN" | "OTHER";
export type KphCatalogLookupStatus = "FOUND" | "NOT_FOUND" | "MANUAL";

export interface KphCreateRequest {
  type: KphType;
  detectedDate: string;
  quantity: number;
  unit: KphUnit;
  condition: KphCondition;
  conditionDetail?: string;
  resolution: KphResolution;
  resolutionDetail?: string;
  barcode?: string;
  manualSkuCode?: string;
  manualProductName?: string;
  manualSupplierName?: string;
  note?: string;
  photoLastModified?: Array<string | null>;
}

export interface KphRecordResponse {
  id: string;
  type: KphType;
  detectedDate: string;
  quantity: number;
  unit: KphUnit;
  condition: string;
  conditionDetail?: string;
  resolution: string;
  resolutionDetail?: string;
  barcode?: string;
  catalogLookupStatus: KphCatalogLookupStatus;
  snapshotSkuCode?: string;
  snapshotProductName?: string;
  snapshotSupplierCode?: string;
  snapshotSupplierName?: string;
  note?: string;
  lifecycleState: "SUBMITTED" | "INVALIDATED";
  storeCode: string;
  storeName: string;
  actorName: string;
  photoCount: number;
  createdAt: string;
}

export interface KphInvalidationRequest {
  recordIds: string[];
  reason: string;
}

export interface CatalogApiClientOptions {
  baseUrl?: string;
  fetchImpl?: typeof fetch;
}

export class CatalogApiError extends Error {
  readonly status: number;
  readonly code: string;

  constructor(status: number, code: string, message: string) {
    super(message);
    this.name = "CatalogApiError";
    this.status = status;
    this.code = code;
  }
}

function joinUrl(baseUrl: string, path: string): string {
  return baseUrl.replace(/\\/$/, "") + path;
}

async function readError(response: Response): Promise<CatalogApiError> {
  let body: { code?: string; message?: string } = {};
  try {
    body = await response.json() as { code?: string; message?: string };
  } catch {
    // Keep a useful error even when a gateway returns a non-JSON response.
  }
  return new CatalogApiError(
    response.status,
    body.code ?? "HTTP_" + response.status,
    body.message ?? "Catalog API request failed with HTTP " + response.status
  );
}

export function createCatalogApiClient(options: CatalogApiClientOptions = {}) {
  const baseUrl = options.baseUrl ?? "";
  const fetchImpl = options.fetchImpl ?? fetch;
  let csrfToken: string | null = null;

  async function requestJson<T>(path: string, init: RequestInit): Promise<T> {
    const cookieToken = csrfToken ?? (typeof document !== "undefined"
      ? document.cookie.split("; ").find((cookie) => cookie.startsWith("XSRF-TOKEN="))?.split("=").slice(1).join("=")
      : undefined);
    const headers: Record<string, string> = {
      Accept: "application/json",
      ...(init.headers as Record<string, string> | undefined)
    };
    if (cookieToken && init.method && init.method !== "GET") {
      headers["X-XSRF-TOKEN"] = cookieToken;
    }
    const response = await fetchImpl(joinUrl(baseUrl, path), {
      ...init,
      credentials: "include",
      headers
    });
    if (!response.ok) throw await readError(response);
    if (response.status === 204) return undefined as T;
    return await response.json() as T;
  }

  return {
    async login(username: string, password: string): Promise<LoginResponse> {
      const response = await requestJson<LoginResponse>("/api/auth/login", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ username, password })
      });
      csrfToken = response.csrfToken;
      return response;
    },

    getCurrentUser(): Promise<UserResponse> {
      return requestJson<UserResponse>("/api/auth/me", { method: "GET" });
    },

    async logout(): Promise<void> {
      await requestJson<unknown>("/api/auth/logout", { method: "POST" });
      csrfToken = null;
    },

    listMyStores(): Promise<StoreMembership[]> {
      return requestJson<StoreMembership[]>("/api/stores", { method: "GET" });
    },

    getMyStore(storeId: string): Promise<StoreMembership> {
      return requestJson<StoreMembership>("/api/stores/" + encodeURIComponent(storeId), { method: "GET" });
    },

    listAdminUsers(): Promise<AdminUser[]> {
      return requestJson<AdminUser[]>("/api/admin/identity/users", { method: "GET" });
    },

    createAdminUser(request: CreateUserRequest): Promise<AdminUser> {
      return requestJson<AdminUser>("/api/admin/identity/users", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(request)
      });
    },

    updateAdminUser(userId: string, request: UpdateUserRequest): Promise<AdminUser> {
      return requestJson<AdminUser>("/api/admin/identity/users/" + encodeURIComponent(userId), {
        method: "PATCH",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(request)
      });
    },

    replaceAdminUserRoles(userId: string, roles: Array<"CATALOG_ADMIN" | "CHAIN_ADMIN">): Promise<AdminUser> {
      return requestJson<AdminUser>("/api/admin/identity/users/" + encodeURIComponent(userId) + "/roles", {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(roles)
      });
    },

    listAdminStores(): Promise<AdminStore[]> {
      return requestJson<AdminStore[]>("/api/admin/stores", { method: "GET" });
    },

    createAdminStore(request: CreateStoreRequest): Promise<AdminStore> {
      return requestJson<AdminStore>("/api/admin/stores", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(request)
      });
    },

    updateAdminStore(storeId: string, request: UpdateStoreRequest): Promise<AdminStore> {
      return requestJson<AdminStore>("/api/admin/stores/" + encodeURIComponent(storeId), {
        method: "PATCH",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(request)
      });
    },

    listAdminStoreMemberships(storeId: string): Promise<AdminMembership[]> {
      return requestJson<AdminMembership[]>("/api/admin/stores/" + encodeURIComponent(storeId) + "/memberships", {
        method: "GET"
      });
    },

    upsertAdminStoreMembership(storeId: string, userId: string, request: MembershipRequest): Promise<AdminMembership> {
      return requestJson<AdminMembership>(
        "/api/admin/stores/" + encodeURIComponent(storeId) + "/memberships/" + encodeURIComponent(userId), {
          method: "PUT",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify(request)
        }
      );
    },

    previewCatalogImport(file: Blob, filename?: string): Promise<CatalogImportPreview> {
      const form = new FormData();
      form.append("file", file, filename ?? (file instanceof File ? file.name : "catalog-upload"));
      return requestJson<CatalogImportPreview>("/api/admin/catalog/imports/preview", {
        method: "POST",
        body: form
      });
    },

    publishCatalogImport(batchId: string): Promise<CatalogPublishResponse> {
      return requestJson<CatalogPublishResponse>(
        "/api/admin/catalog/imports/" + encodeURIComponent(batchId) + "/publish",
        { method: "POST" }
      );
    },

    lookupCatalogBarcode(barcode: string): Promise<CatalogLookupResponse> {
      const query = new URLSearchParams({ barcode });
      return requestJson<CatalogLookupResponse>(
        "/api/catalog/lookup?" + query.toString(),
        { method: "GET" }
      );
    },

    listKphRecords(storeId: string): Promise<KphRecordResponse[]> {
      return requestJson<KphRecordResponse[]>(
        "/api/stores/" + encodeURIComponent(storeId) + "/kph", { method: "GET" }
      );
    },

    createKphRecord(storeId: string, request: KphCreateRequest, photos: File[]): Promise<KphRecordResponse> {
      const form = new FormData();
      form.append("payload", new Blob([JSON.stringify(request)], { type: "application/json" }));
      photos.forEach((photo) => form.append("photos", photo, photo.name));
      return requestJson<KphRecordResponse>(
        "/api/stores/" + encodeURIComponent(storeId) + "/kph", { method: "POST", body: form }
      );
    },

    invalidateKphRecords(storeId: string, request: KphInvalidationRequest): Promise<KphRecordResponse[]> {
      return requestJson<KphRecordResponse[]>(
        "/api/stores/" + encodeURIComponent(storeId) + "/kph/invalidate",
        { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(request) }
      );
    },

    kphPhotoUrl(storeId: string, recordId: string, ordinal: number): string {
      return joinUrl(baseUrl, "/api/stores/" + encodeURIComponent(storeId) + "/kph/"
        + encodeURIComponent(recordId) + "/photos/" + ordinal);
    }
  };
}

export type CatalogApiClient = ReturnType<typeof createCatalogApiClient>;
`;

fs.mkdirSync(path.dirname(outputPath), { recursive: true });
fs.writeFileSync(outputPath, generated);
console.log(`Generated ${path.relative(root, outputPath)} from ${path.relative(root, specPath)}`);
