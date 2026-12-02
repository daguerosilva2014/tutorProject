export type User = { id: string; name: string; username: string; role: 'ADMIN' | 'TEACHER' }
export type Session = { accessToken: string; user: User }
export type Student = { id: string; name: string; contactNumber: string | null; notes: string | null; status: 'ACTIVE' | 'INACTIVE'; createdAt: string }
export type StudentInput = { name: string; contactNumber: string | null; notes: string | null }
export type Subject = { id: string; name: string; description: string | null; status: 'ACTIVE' | 'INACTIVE' }
export type SubjectInput = { name: string; description: string | null }
export type Teacher = { id: string; name: string; username: string; role: 'TEACHER'; enabled: boolean }
export type AcademyClass = { id: string; date: string; startTime: string; endTime: string; teacher: { id: string; name: string }; status: 'SCHEDULED' | 'FINALIZED' | 'CANCELLED'; notes: string | null }
export type ClassInput = { date: string; startTime: string; endTime: string; notes: string | null }
export type CreateClassInput = ClassInput & { teacherId: string | null }
export type ClassFilters = { from: string; to: string; teacherId: string; status: string }
export type ManagedUser = { id: string; name: string; username: string; role: 'ADMIN' | 'TEACHER'; enabled: boolean; createdAt: string }
export type UserInput = { name: string; username: string; password: string; role: ManagedUser['role'] }
export type UserUpdate = { name: string; role: ManagedUser['role']; enabled: boolean }
export type ClassPackage = { id: string; studentId: string; totalClasses: number; usedClasses: number; remainingClasses: number; price: number; paidAmount: number; outstandingAmount: number; usageStatus: 'PENDING' | 'IN_USE' | 'EXHAUSTED'; paymentStatus: 'PENDING' | 'PARTIAL' | 'PAID'; purchasedAt: string }
export type PackageInput = { totalClasses: number; price: number; purchasedAt: string }
export type PaymentInput = { amount: number; paidAt: string; method: 'CASH' | 'TRANSFER' | null; notes: string | null }
export type Payment = { id: string; amount: number; paidAt: string; method: PaymentInput['method']; notes: string | null; registeredBy: string; outstandingAmount: number }
export type Participation = { id: string; classId: string; student: { id: string; name: string }; subjects: { id: string; name: string }[]; billingMode: 'PACKAGE' | 'PER_CLASS'; unitPrice: number | null; attendanceStatus: 'PENDING' | 'PRESENT' | 'ABSENT' | 'JUSTIFIED_ABSENCE'; absenceNotifiedAt: string | null; consumptionStatus: string; consumedPackageId: string | null; paidAmount: number; outstandingAmount: number; recoveryTargetId: string | null }
export type ParticipationInput = { studentId: string; billingMode: Participation['billingMode']; unitPrice?: number; subjectIds: string[] }
export type Recovery = { originalParticipationId: string; targetParticipationId: string; status: 'RECOVERED' }
export type PageResult<T> = { items: T[]; page: number; size: number; totalItems: number; totalPages: number }
export type PageQuery = { page?: number; size?: number }
export type UserFilters = { role: string; status: string }
export type StudentHistoryItem = { type: 'CLASS' | 'ATTENDANCE' | 'RECOVERY' | 'PACKAGE_PAYMENT' | 'PER_CLASS_PAYMENT'; occurredAt: string; entityId: string; title: string; detail: string }
export type AuditEntry = { id: string; occurredAt: string; actorUserId: string | null; actorName: string; studentId: string | null; entityType: string; entityId: string; operation: string; before: Record<string, unknown> | null; after: Record<string, unknown> | null }
export type AuditFilters = { entityType: string; entityId: string; userId: string; from: string; to: string; page: number }

export class ApiError extends Error {
  readonly status: number
  readonly code: string | null

  constructor(status: number, code: string | null = null) {
    super(`API request failed: ${status}`)
    this.status = status
    this.code = code
  }
}

export const DEFAULT_PAGE_SIZE = 20
/** Tamaño máximo que acepta la API; lo usan los selectores que necesitan ver todas las opciones. */
export const SELECTOR_PAGE_SIZE = 100

function setPage(query: URLSearchParams, { page = 0, size = DEFAULT_PAGE_SIZE }: PageQuery) {
  query.set('page', String(page))
  query.set('size', String(size))
}

async function readResponse<T>(response: Response): Promise<T> {
  if (!response.ok) {
    const body = await response.json().catch(() => null) as { code?: string } | null
    throw new ApiError(response.status, body?.code ?? null)
  }
  return response.json() as Promise<T>
}

export async function login(username: string, password: string): Promise<Session> {
  const response = await fetch('/api/v1/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username, password }),
  })
  return readResponse<Session>(response)
}

export async function getStudents(token: string, search: string, status: string, signal: AbortSignal, pageQuery: PageQuery = {}): Promise<PageResult<Student>> {
  const query = new URLSearchParams()
  if (search) query.set('search', search)
  if (status !== 'ALL') query.set('status', status)
  setPage(query, pageQuery)
  const response = await fetch(`/api/v1/students?${query}`, {
    headers: { Authorization: `Bearer ${token}` },
    signal,
  })
  return readResponse<PageResult<Student>>(response)
}

async function authorizedRequest<T>(url: string, token: string, method: 'GET' | 'POST' | 'PATCH' | 'PUT', body?: unknown): Promise<T> {
  const response = await fetch(url, {
    method,
    headers: { Authorization: `Bearer ${token}`, ...(body ? { 'Content-Type': 'application/json' } : {}) },
    ...(body ? { body: JSON.stringify(body) } : {}),
  })
  return readResponse<T>(response)
}

export function getStudent(token: string, id: string): Promise<Student> {
  return authorizedRequest(`/api/v1/students/${id}`, token, 'GET')
}

export function getStudentHistory(token: string, id: string, type: string, page: number): Promise<PageResult<StudentHistoryItem>> {
  const query = new URLSearchParams({ page: String(page), size: '10' })
  if (type) query.set('type', type)
  return authorizedRequest(`/api/v1/students/${id}/history?${query}`, token, 'GET')
}

export function getAuditEntries(token: string, filters: AuditFilters): Promise<PageResult<AuditEntry>> {
  const query = new URLSearchParams({ page: String(filters.page), size: '20' })
  if (filters.entityType) query.set('entityType', filters.entityType)
  if (filters.entityId) query.set('entityId', filters.entityId)
  if (filters.userId) query.set('userId', filters.userId)
  if (filters.from) query.set('from', new Date(`${filters.from}T00:00:00`).toISOString())
  if (filters.to) query.set('to', new Date(`${filters.to}T23:59:59`).toISOString())
  return authorizedRequest(`/api/v1/audit-entries?${query}`, token, 'GET')
}

export function createStudent(token: string, input: StudentInput): Promise<Student> {
  return authorizedRequest('/api/v1/students', token, 'POST', input)
}

export function updateStudent(token: string, id: string, input: StudentInput): Promise<Student> {
  return authorizedRequest(`/api/v1/students/${id}`, token, 'PATCH', input)
}

export function changeStudentStatus(token: string, id: string, status: Student['status']): Promise<Student> {
  return authorizedRequest(`/api/v1/students/${id}/status`, token, 'PATCH', { status })
}

export async function getSubjects(token: string, search: string, status: string, signal: AbortSignal, pageQuery: PageQuery = {}): Promise<PageResult<Subject>> {
  const query = new URLSearchParams()
  if (search) query.set('search', search)
  if (status !== 'ALL') query.set('status', status)
  setPage(query, pageQuery)
  const response = await fetch(`/api/v1/subjects?${query}`, {
    headers: { Authorization: `Bearer ${token}` },
    signal,
  })
  return readResponse<PageResult<Subject>>(response)
}

export function getSubject(token: string, id: string): Promise<Subject> {
  return authorizedRequest(`/api/v1/subjects/${id}`, token, 'GET')
}

export function createSubject(token: string, input: SubjectInput): Promise<Subject> {
  return authorizedRequest('/api/v1/subjects', token, 'POST', input)
}

export function updateSubject(token: string, id: string, input: SubjectInput): Promise<Subject> {
  return authorizedRequest(`/api/v1/subjects/${id}`, token, 'PATCH', input)
}

export function changeSubjectStatus(token: string, id: string, status: Subject['status']): Promise<Subject> {
  return authorizedRequest(`/api/v1/subjects/${id}/status`, token, 'PATCH', { status })
}

export async function getActiveTeachers(token: string): Promise<PageResult<Teacher>> {
  return authorizedRequest(`/api/v1/users?role=TEACHER&status=ACTIVE&page=0&size=${SELECTOR_PAGE_SIZE}`, token, 'GET')
}

export async function getClasses(token: string, filters: ClassFilters, signal: AbortSignal, pageQuery: PageQuery = {}): Promise<PageResult<AcademyClass>> {
  const query = new URLSearchParams()
  if (filters.from) query.set('from', filters.from)
  if (filters.to) query.set('to', filters.to)
  if (filters.teacherId) query.set('teacherId', filters.teacherId)
  if (filters.status !== 'ALL') query.set('status', filters.status)
  setPage(query, pageQuery)
  const response = await fetch(`/api/v1/classes?${query}`, {
    headers: { Authorization: `Bearer ${token}` }, signal,
  })
  return readResponse<PageResult<AcademyClass>>(response)
}

/** Trae todas las clases del rango recorriendo las páginas, para que el calendario no oculte ninguna. */
export async function getClassesInRange(token: string, from: string, to: string, signal: AbortSignal): Promise<AcademyClass[]> {
  const filters: ClassFilters = { from, to, teacherId: '', status: 'ALL' }
  const classes: AcademyClass[] = []
  let page = 0
  let totalPages = 1
  while (page < totalPages) {
    const result = await getClasses(token, filters, signal, { page, size: SELECTOR_PAGE_SIZE })
    classes.push(...result.items)
    totalPages = result.totalPages
    page++
  }
  return classes
}

export function getClass(token: string, id: string): Promise<AcademyClass> {
  return authorizedRequest(`/api/v1/classes/${id}`, token, 'GET')
}

export function createClass(token: string, input: CreateClassInput): Promise<AcademyClass> {
  return authorizedRequest('/api/v1/classes', token, 'POST', input)
}

export function updateClass(token: string, id: string, input: ClassInput): Promise<AcademyClass> {
  return authorizedRequest(`/api/v1/classes/${id}`, token, 'PATCH', input)
}

export function cancelClass(token: string, id: string): Promise<AcademyClass> {
  return authorizedRequest(`/api/v1/classes/${id}/cancel`, token, 'POST')
}

export function getUsers(token: string, filters: UserFilters, pageQuery: PageQuery = {}): Promise<PageResult<ManagedUser>> {
  const query = new URLSearchParams()
  if (filters.role !== 'ALL') query.set('role', filters.role)
  if (filters.status !== 'ALL') query.set('status', filters.status)
  setPage(query, pageQuery)
  return authorizedRequest(`/api/v1/users?${query}`, token, 'GET')
}

export function getUser(token: string, id: string): Promise<ManagedUser> {
  return authorizedRequest(`/api/v1/users/${id}`, token, 'GET')
}

export function createUser(token: string, input: UserInput): Promise<ManagedUser> {
  return authorizedRequest('/api/v1/users', token, 'POST', input)
}

export function updateUser(token: string, id: string, input: UserUpdate): Promise<ManagedUser> {
  return authorizedRequest(`/api/v1/users/${id}`, token, 'PATCH', input)
}

export function getPackages(token: string, studentId: string): Promise<ClassPackage[]> {
  return authorizedRequest(`/api/v1/students/${studentId}/packages`, token, 'GET')
}

export function getPackage(token: string, id: string): Promise<ClassPackage> {
  return authorizedRequest(`/api/v1/packages/${id}`, token, 'GET')
}

export function createPackage(token: string, studentId: string, input: PackageInput): Promise<ClassPackage> {
  return authorizedRequest(`/api/v1/students/${studentId}/packages`, token, 'POST', input)
}

export function getPackagePayments(token: string, packageId: string): Promise<Payment[]> {
  return authorizedRequest(`/api/v1/packages/${packageId}/payments`, token, 'GET')
}

export function createPackagePayment(token: string, packageId: string, input: PaymentInput): Promise<Payment> {
  return authorizedRequest(`/api/v1/packages/${packageId}/payments`, token, 'POST', input)
}

export function getParticipants(token: string, classId: string): Promise<Participation[]> {
  return authorizedRequest(`/api/v1/classes/${classId}/participants`, token, 'GET')
}

export function addParticipant(token: string, classId: string, input: ParticipationInput): Promise<Participation> {
  return authorizedRequest(`/api/v1/classes/${classId}/participants`, token, 'POST', input)
}

export function replaceParticipationSubjects(token: string, participationId: string, subjectIds: string[]): Promise<Participation> {
  return authorizedRequest(`/api/v1/class-participations/${participationId}`, token, 'PATCH', { subjectIds })
}

export function recordAttendance(token: string, participationId: string, status: 'PRESENT' | 'ABSENT'): Promise<Participation> {
  return authorizedRequest(`/api/v1/class-participations/${participationId}/attendance`, token, 'PUT', { status })
}

export function getParticipationPayments(token: string, participationId: string): Promise<Payment[]> {
  return authorizedRequest(`/api/v1/class-participations/${participationId}/payments`, token, 'GET')
}

export function createParticipationPayment(token: string, participationId: string, input: PaymentInput): Promise<Payment> {
  return authorizedRequest(`/api/v1/class-participations/${participationId}/payments`, token, 'POST', input)
}

export function assignRecovery(token: string, participationId: string, targetClassId: string): Promise<Recovery> {
  return authorizedRequest(`/api/v1/class-participations/${participationId}/recovery`, token, 'POST', { targetClassId })
}
