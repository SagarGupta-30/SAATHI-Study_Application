export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  errors?: Record<string, string> | unknown;
  timestamp: string;
}

export interface UserDto {
  id: string;
  email: string;
  firstName: string;
  lastName: string;
  displayName: string;
  profileImageUrl?: string;
  institution?: string;
  timezone: string;
  status: string;
  role: string;
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  user: UserDto;
}

export type ScheduleVisibility = 'PRIVATE' | 'PARTNERS_ONLY' | 'PUBLIC';

export interface UserPrivacySettingsDto {
  id: string;
  scheduleVisibility: ScheduleVisibility;
  sessionVisibility: ScheduleVisibility;
  statsVisibility: ScheduleVisibility;
}

export interface UserProfileResponse {
  id: string;
  email: string;
  firstName: string;
  lastName: string;
  displayName: string;
  profileImageUrl?: string;
  institution?: string;
  timezone: string;
  status: string;
  role: string;
  createdAt: string;
  privacySettings?: UserPrivacySettingsDto;
}

export interface UserProfileUpdateRequest {
  firstName: string;
  lastName: string;
  displayName: string;
  institution?: string;
  timezone: string;
}

export interface UserPrivacySettingsUpdateRequest {
  scheduleVisibility: ScheduleVisibility;
  sessionVisibility: ScheduleVisibility;
  statsVisibility: ScheduleVisibility;
}

export type SubjectCategory = 'ACADEMIC' | 'COMPETITIVE' | 'SKILL' | 'PERSONAL';

export interface SubjectDto {
  id: string;
  name: string;
  code?: string;
  colorCode: string;
  category: SubjectCategory;
  custom: boolean;
  createdAt: string;
}

export interface SubjectCreateRequest {
  name: string;
  code?: string;
  colorCode?: string;
  category?: SubjectCategory;
}

export interface SubjectUpdateRequest {
  name: string;
  code?: string;
  colorCode?: string;
  category?: SubjectCategory;
}

export type SessionType = 'POMODORO' | 'CUSTOM' | 'DEEP_FOCUS';
export type SessionStatus = 'PLANNED' | 'RUNNING' | 'PAUSED' | 'COMPLETED' | 'CANCELLED';

export interface StudySessionResponse {
  id: string;
  subject: SubjectDto;
  sessionType: SessionType;
  status: SessionStatus;
  objective?: string;
  plannedDurationSeconds: number;
  actualDurationSeconds: number;
  currentElapsedSeconds: number;
  startedAt: string;
  completedAt?: string;
  lastResumedAt?: string;
  createdAt: string;
}

export interface StartSessionRequest {
  subjectId: string;
  sessionType: SessionType;
  plannedDurationSeconds: number;
  objective?: string;
  goalId?: string;
  dailyScheduleId?: string;
}

export interface TodayFocusSummaryResponse {
  todayFocusSeconds: number;
  completedSessionCount: number;
  activeSession?: StudySessionResponse;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
}

export function getApiBaseUrl(): string {
  if (process.env.NEXT_PUBLIC_API_URL) {
    const url = process.env.NEXT_PUBLIC_API_URL.replace(/\/+$/, '');
    return url.endsWith('/api') ? url : `${url}/api`;
  }
  if (process.env.NEXT_PUBLIC_API_BASE_URL) {
    return process.env.NEXT_PUBLIC_API_BASE_URL.replace(/\/+$/, '');
  }
  return 'http://localhost:8080/api';
}

export function getWebSocketUrl(): string {
  if (process.env.NEXT_PUBLIC_WS_URL) {
    return process.env.NEXT_PUBLIC_WS_URL;
  }
  if (process.env.NEXT_PUBLIC_API_URL || process.env.NEXT_PUBLIC_API_BASE_URL) {
    const apiBase = getApiBaseUrl();
    const wsBase = apiBase
      .replace(/^http:\/\//i, 'ws://')
      .replace(/^https:\/\//i, 'wss://')
      .replace(/\/api\/?$/, '');
    return `${wsBase}/ws`;
  }
  if (typeof window !== 'undefined') {
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const host = window.location.hostname === 'localhost' ? 'localhost:8080' : window.location.host;
    return `${protocol}//${host}/ws`;
  }
  return 'ws://localhost:8080/ws';
}

const API_BASE_URL = getApiBaseUrl();

let memoryToken: string | null = null;

export const setAccessToken = (token: string | null) => {
  memoryToken = token;
};

export const getAccessToken = (): string | null => {
  return memoryToken;
};

export async function apiFetch<T>(
  endpoint: string,
  options: RequestInit = {}
): Promise<ApiResponse<T>> {
  const headers = new Headers(options.headers || {});
  if (!headers.has('Content-Type') && !(options.body instanceof FormData)) {
    headers.set('Content-Type', 'application/json');
  }

  if (memoryToken && !headers.has('Authorization')) {
    headers.set('Authorization', `Bearer ${memoryToken}`);
  }

  const config: RequestInit = {
    ...options,
    headers,
    credentials: 'include',
  };

  const response = await fetch(`${getApiBaseUrl()}${endpoint}`, config);

  if (response.status === 401 && !endpoint.startsWith('/auth/')) {
    try {
      const refreshRes = await fetch(`${API_BASE_URL}/auth/refresh`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        credentials: 'include',
      });

      if (refreshRes.ok) {
        const refreshData: ApiResponse<AuthResponse> = await refreshRes.json();
        setAccessToken(refreshData.data.accessToken);

        headers.set('Authorization', `Bearer ${refreshData.data.accessToken}`);
        const retryResponse = await fetch(`${API_BASE_URL}${endpoint}`, {
          ...options,
          headers,
          credentials: 'include',
        });
        return await retryResponse.json();
      }
    } catch {
      setAccessToken(null);
    }
  }

  const data: ApiResponse<T> = await response.json();
  if (!response.ok || !data.success) {
    const errorMsg = data.message || `HTTP ${response.status} - Request failed`;
    throw new Error(errorMsg);
  }

  return data;
}

// User Profile & Privacy API Helpers
export const getUserProfile = () => apiFetch<UserProfileResponse>('/users/me');
export const updateUserProfile = (data: UserProfileUpdateRequest) =>
  apiFetch<UserProfileResponse>('/users/me', {
    method: 'PATCH',
    body: JSON.stringify(data),
  });

export const getUserPrivacy = () => apiFetch<UserPrivacySettingsDto>('/users/me/privacy');
export const updateUserPrivacy = (data: UserPrivacySettingsUpdateRequest) =>
  apiFetch<UserPrivacySettingsDto>('/users/me/privacy', {
    method: 'PATCH',
    body: JSON.stringify(data),
  });

// Subject API Helpers
export const getSubjects = () => apiFetch<SubjectDto[]>('/subjects');
export const createSubject = (data: SubjectCreateRequest) =>
  apiFetch<SubjectDto>('/subjects', {
    method: 'POST',
    body: JSON.stringify(data),
  });

export const updateSubject = (id: string, data: SubjectUpdateRequest) =>
  apiFetch<SubjectDto>(`/subjects/${id}`, {
    method: 'PATCH',
    body: JSON.stringify(data),
  });

export const deleteSubject = (id: string) =>
  apiFetch<void>(`/subjects/${id}`, {
    method: 'DELETE',
  });

// Study Session API Helpers
export const startStudySession = (data: StartSessionRequest) =>
  apiFetch<StudySessionResponse>('/study/sessions', {
    method: 'POST',
    body: JSON.stringify(data),
  });

export const getActiveStudySession = () =>
  apiFetch<StudySessionResponse>('/study/sessions/active');

export const getTodayFocusSummary = () =>
  apiFetch<TodayFocusSummaryResponse>('/study/sessions/today');

export const getStudySessionHistory = (params: { page?: number; size?: number; subjectId?: string; status?: SessionStatus }) => {
  const query = new URLSearchParams();
  if (params.page !== undefined) query.set('page', params.page.toString());
  if (params.size !== undefined) query.set('size', params.size.toString());
  if (params.subjectId) query.set('subjectId', params.subjectId);
  if (params.status) query.set('status', params.status);

  return apiFetch<PageResponse<StudySessionResponse>>(`/study/sessions?${query.toString()}`);
};

export const pauseStudySession = (id: string) =>
  apiFetch<StudySessionResponse>(`/study/sessions/${id}/pause`, { method: 'POST' });

export const resumeStudySession = (id: string) =>
  apiFetch<StudySessionResponse>(`/study/sessions/${id}/resume`, { method: 'POST' });

export const completeStudySession = (id: string) =>
  apiFetch<StudySessionResponse>(`/study/sessions/${id}/complete`, { method: 'POST' });

export const cancelStudySession = (id: string) =>
  apiFetch<StudySessionResponse>(`/study/sessions/${id}/cancel`, { method: 'POST' });

// ─── Goal Types ───────────────────────────────────────────────────────────────

export type GoalStatus = 'TODO' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED';
export type GoalType = 'PERSONAL' | 'DAILY' | 'WEEKLY';
export type GoalPriority = 'LOW' | 'MEDIUM' | 'HIGH' | 'URGENT';

export interface GoalResponse {
  id: string;
  title: string;
  description?: string;
  subject?: SubjectDto;
  goalType: GoalType;
  priority: GoalPriority;
  status: GoalStatus;
  progress: number;
  targetDate?: string;
  completedAt?: string;
  createdAt: string;
  updatedAt: string;
}

export interface CreateGoalRequest {
  title: string;
  description?: string;
  subjectId?: string;
  goalType: GoalType;
  priority: GoalPriority;
  targetDate?: string;
}

export interface UpdateGoalRequest {
  title?: string;
  description?: string;
  subjectId?: string;
  clearSubject?: boolean;
  priority?: GoalPriority;
  targetDate?: string;
  clearTargetDate?: boolean;
  progress?: number;
}

export interface TodayGoalsSummaryResponse {
  goals: GoalResponse[];
  totalCount: number;
  completedCount: number;
  activeGoalCount: number;
  overdueGoalCount: number;
}

// ─── Goal API Helpers ────────────────────────────────────────────────────────

export const createGoal = (data: CreateGoalRequest) =>
  apiFetch<GoalResponse>('/goals', {
    method: 'POST',
    body: JSON.stringify(data),
  });

export const listGoals = (params: {
  page?: number;
  size?: number;
  status?: GoalStatus;
  goalType?: GoalType;
  priority?: GoalPriority;
  subjectId?: string;
}) => {
  const q = new URLSearchParams();
  if (params.page !== undefined) q.set('page', params.page.toString());
  if (params.size !== undefined) q.set('size', params.size.toString());
  if (params.status) q.set('status', params.status);
  if (params.goalType) q.set('goalType', params.goalType);
  if (params.priority) q.set('priority', params.priority);
  if (params.subjectId) q.set('subjectId', params.subjectId);
  return apiFetch<PageResponse<GoalResponse>>(`/goals?${q.toString()}`);
};

export const getTodayGoals = () =>
  apiFetch<TodayGoalsSummaryResponse>('/goals/today');

export const getActiveGoals = () =>
  apiFetch<GoalResponse[]>('/goals/active');

export const getGoalById = (id: string) =>
  apiFetch<GoalResponse>(`/goals/${id}`);

export const updateGoal = (id: string, data: UpdateGoalRequest) =>
  apiFetch<GoalResponse>(`/goals/${id}`, {
    method: 'PATCH',
    body: JSON.stringify(data),
  });

export const updateGoalProgress = (id: string, progress: number) =>
  apiFetch<GoalResponse>(`/goals/${id}/progress`, {
    method: 'PATCH',
    body: JSON.stringify({ progress }),
  });

export const startGoal = (id: string) =>
  apiFetch<GoalResponse>(`/goals/${id}/start`, { method: 'POST' });

export const completeGoal = (id: string) =>
  apiFetch<GoalResponse>(`/goals/${id}/complete`, { method: 'POST' });

export const cancelGoal = (id: string) =>
  apiFetch<GoalResponse>(`/goals/${id}/cancel`, { method: 'POST' });

export const deleteGoal = (id: string) =>
  apiFetch<void>(`/goals/${id}`, { method: 'DELETE' });

// ─── Schedule & Timetable Types ─────────────────────────────────────────────

export type DayOfWeek = 'MONDAY' | 'TUESDAY' | 'WEDNESDAY' | 'THURSDAY' | 'FRIDAY' | 'SATURDAY' | 'SUNDAY';

export type ActivityType =
  | 'STUDY'
  | 'CLASS'
  | 'ASSIGNMENT'
  | 'BREAK'
  | 'MEAL'
  | 'EXERCISE'
  | 'SLEEP'
  | 'PERSONAL'
  | 'OTHER';

export type ScheduleStatus = 'PLANNED' | 'IN_PROGRESS' | 'COMPLETED' | 'SKIPPED' | 'CANCELLED';

export interface TimetableEntryResponse {
  id: string;
  dayOfWeek: DayOfWeek;
  startTime: string;
  endTime: string;
  durationMinutes: number;
  title: string;
  activityType: ActivityType;
  subject?: SubjectDto;
  isActive: boolean;
  notes?: string;
  createdAt: string;
  updatedAt: string;
}

export interface TimetableEntryRequest {
  dayOfWeek: DayOfWeek;
  startTime: string;
  endTime: string;
  title: string;
  activityType: ActivityType;
  subjectId?: string;
  notes?: string;
  isActive?: boolean;
}

export interface DailyScheduleResponse {
  id: string;
  scheduleDate: string;
  startTime: string;
  endTime: string;
  plannedDurationMinutes: number;
  actualDurationMinutes: number;
  title: string;
  activityType: ActivityType;
  status: ScheduleStatus;
  subject?: SubjectDto;
  goalId?: string;
  goalTitle?: string;
  sourceTimetableEntryId?: string;
  notes?: string;
  createdAt: string;
  updatedAt: string;
}

export interface DailyScheduleRequest {
  scheduleDate: string;
  startTime: string;
  endTime: string;
  title: string;
  activityType: ActivityType;
  subjectId?: string;
  goalId?: string;
  notes?: string;
}

export interface DailyScheduleSummaryResponse {
  scheduleDate: string;
  totalBlocks: number;
  plannedStudyDurationMinutes: number;
  actualStudyDurationMinutes: number;
  completedStudyBlocks: number;
  skippedStudyBlocks: number;
  totalStudyBlocks: number;
  adherencePercentage: number;
}

export interface DailyScheduleWithMetricsResponse {
  schedules: DailyScheduleResponse[];
  summary: DailyScheduleSummaryResponse;
}

// ─── Schedule & Timetable API Helpers ───────────────────────────────────────

export const getTimetable = () =>
  apiFetch<TimetableEntryResponse[]>('/schedule/timetable');

export const createTimetableEntry = (data: TimetableEntryRequest) =>
  apiFetch<TimetableEntryResponse>('/schedule/timetable', {
    method: 'POST',
    body: JSON.stringify(data),
  });

export const getTimetableEntryById = (id: string) =>
  apiFetch<TimetableEntryResponse>(`/schedule/timetable/${id}`);

export const updateTimetableEntry = (id: string, data: TimetableEntryRequest) =>
  apiFetch<TimetableEntryResponse>(`/schedule/timetable/${id}`, {
    method: 'PATCH',
    body: JSON.stringify(data),
  });

export const deleteTimetableEntry = (id: string) =>
  apiFetch<void>(`/schedule/timetable/${id}`, { method: 'DELETE' });

export const toggleTimetableEntry = (id: string) =>
  apiFetch<TimetableEntryResponse>(`/schedule/timetable/${id}/toggle`, {
    method: 'PATCH',
  });

export const getDailySchedule = (date?: string) => {
  const q = date ? `?date=${date}` : '';
  return apiFetch<DailyScheduleWithMetricsResponse>(`/schedule/daily${q}`);
};

export const createDailySchedule = (data: DailyScheduleRequest) =>
  apiFetch<DailyScheduleResponse>('/schedule/daily', {
    method: 'POST',
    body: JSON.stringify(data),
  });

export const getDailyScheduleById = (id: string) =>
  apiFetch<DailyScheduleResponse>(`/schedule/daily/${id}`);

export const updateDailySchedule = (id: string, data: DailyScheduleRequest) =>
  apiFetch<DailyScheduleResponse>(`/schedule/daily/${id}`, {
    method: 'PATCH',
    body: JSON.stringify(data),
  });

export const deleteDailySchedule = (id: string) =>
  apiFetch<void>(`/schedule/daily/${id}`, { method: 'DELETE' });

export const startDailySchedule = (id: string) =>
  apiFetch<DailyScheduleResponse>(`/schedule/daily/${id}/start`, { method: 'POST' });

export const completeDailySchedule = (id: string) =>
  apiFetch<DailyScheduleResponse>(`/schedule/daily/${id}/complete`, { method: 'POST' });

export const skipDailySchedule = (id: string) =>
  apiFetch<DailyScheduleResponse>(`/schedule/daily/${id}/skip`, { method: 'POST' });

export const cancelDailySchedule = (id: string) =>
  apiFetch<DailyScheduleResponse>(`/schedule/daily/${id}/cancel`, { method: 'POST' });

export const getDailySummary = (date?: string) => {
  const q = date ? `?date=${date}` : '';
  return apiFetch<DailyScheduleSummaryResponse>(`/schedule/daily/summary${q}`);
};

// ─── Study Partner Types ───────────────────────────────────────────────────

export type PartnerStatus = 'ACTIVE' | 'REMOVED' | 'BLOCKED';
export type PartnerRequestStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED' | 'CANCELLED';

export interface UserSearchResponse {
  id: string;
  displayName: string;
  firstName: string;
  lastName: string;
  institution?: string;
  profileImageUrl?: string;
  relationshipStatus: 'NONE' | 'REQUEST_SENT' | 'REQUEST_RECEIVED' | 'CONNECTED';
  requestId?: string;
}

export interface PartnerRequestResponse {
  id: string;
  senderId: string;
  senderDisplayName: string;
  senderFirstName: string;
  senderLastName: string;
  senderInstitution?: string;
  receiverId: string;
  receiverDisplayName: string;
  receiverFirstName: string;
  receiverLastName: string;
  receiverInstitution?: string;
  status: PartnerRequestStatus;
  createdAt: string;
}

export interface PartnerSummaryResponse {
  userId: string;
  displayName: string;
  firstName: string;
  lastName: string;
  institution?: string;
  profileImageUrl?: string;
  establishedAt: string;
  status: PartnerStatus;
}

export interface PartnerDetailResponse {
  userId: string;
  displayName: string;
  firstName: string;
  lastName: string;
  institution?: string;
  profileImageUrl?: string;
  establishedAt: string;
  connectionStatus: string;
  scheduleVisibility: string;
  sessionVisibility: string;
  statsVisibility: string;
  subjects?: SubjectDto[];
  todayFocusSeconds?: number;
  todayCompletedSessions?: number;
  todayCompletedGoals?: number;
  todayAdherencePercentage?: number;
  studyStatus: string;
  currentSubjectName?: string;
}

export interface PartnerStudyStatusResponse {
  userId: string;
  status: 'STUDYING' | 'OFFLINE' | 'PRIVATE';
  currentSubjectName?: string;
  activeSince?: string;
}

// ─── Study Partner API Helpers ─────────────────────────────────────────────

export const searchUsers = (q: string, page = 0, size = 10) =>
  apiFetch<PageResponse<UserSearchResponse>>(`/partners/search?q=${encodeURIComponent(q)}&page=${page}&size=${size}`);

export const sendPartnerRequest = (userId: string) =>
  apiFetch<PartnerRequestResponse>('/partners/requests', {
    method: 'POST',
    body: JSON.stringify({ userId }),
  });

export const getIncomingPartnerRequests = () =>
  apiFetch<PartnerRequestResponse[]>('/partners/requests/incoming');

export const getOutgoingPartnerRequests = () =>
  apiFetch<PartnerRequestResponse[]>('/partners/requests/outgoing');

export const acceptPartnerRequest = (requestId: string) =>
  apiFetch<PartnerSummaryResponse>(`/partners/requests/${requestId}/accept`, {
    method: 'POST',
  });

export const rejectPartnerRequest = (requestId: string) =>
  apiFetch<PartnerRequestResponse>(`/partners/requests/${requestId}/reject`, {
    method: 'POST',
  });

export const cancelPartnerRequest = (requestId: string) =>
  apiFetch<PartnerRequestResponse>(`/partners/requests/${requestId}/cancel`, {
    method: 'POST',
  });

export const getPartners = () =>
  apiFetch<PartnerSummaryResponse[]>('/partners');

export const removePartner = (partnerId: string) =>
  apiFetch<void>(`/partners/${partnerId}`, { method: 'DELETE' });

export const getPartnerDetail = (partnerId: string) =>
  apiFetch<PartnerDetailResponse>(`/partners/${partnerId}`);

export const getPartnerSchedule = (partnerId: string, date?: string) => {
  const q = date ? `?date=${date}` : '';
  return apiFetch<DailyScheduleResponse[]>(`/partners/${partnerId}/schedule${q}`);
};

export const getPartnerTodayStats = (partnerId: string) =>
  apiFetch<DailyScheduleSummaryResponse>(`/partners/${partnerId}/stats/today`);

export const getPartnerStudyStatus = (partnerId: string) =>
  apiFetch<PartnerStudyStatusResponse>(`/partners/${partnerId}/study-status`);

// ─── Real-Time Presence & Shared Session Types ─────────────────────────────

export type PresenceStatus = 'OFFLINE' | 'ONLINE' | 'STUDYING' | 'PAUSED';
export type SharedSessionState = 'WAITING' | 'ACTIVE' | 'PAUSED' | 'COMPLETED' | 'CANCELLED';
export type ParticipantStatus = 'INVITED' | 'JOINED' | 'LEFT' | 'DECLINED' | 'DISCONNECTED';

export interface UserPresenceDto {
  userId: string;
  displayName: string;
  status: PresenceStatus;
  lastSeen: string;
  currentSubjectName?: string;
  currentSubjectColor?: string;
  sharedSessionId?: string;
}

export interface PresenceEvent {
  eventType: string;
  userId: string;
  displayName: string;
  status: PresenceStatus;
  subjectName?: string;
  subjectColor?: string;
  sharedSessionId?: string;
  timestamp: string;
}

export interface StudyInvitationRequest {
  partnerId: string;
  subjectId?: string;
  plannedDurationSeconds: number;
  objective?: string;
}

export interface StudyInvitationEvent {
  sharedSessionId: string;
  hostId: string;
  hostDisplayName: string;
  subjectName?: string;
  subjectColor?: string;
  plannedDurationSeconds: number;
  objective?: string;
  createdAt: string;
}

export interface SharedSessionParticipantDto {
  userId: string;
  displayName: string;
  firstName?: string;
  lastName?: string;
  status: ParticipantStatus;
  joinedAt: string;
  leftAt?: string;
  participationDurationSeconds: number;
}

export interface SharedStudySessionDto {
  id: string;
  hostId: string;
  hostDisplayName: string;
  hostFirstName?: string;
  hostLastName?: string;
  title: string;
  subjectId?: string;
  subjectName?: string;
  subjectColor?: string;
  sessionType: SessionType;
  sessionState: SharedSessionState;
  plannedDurationSeconds: number;
  remainingSeconds: number;
  totalPausedDurationSeconds: number;
  objective?: string;
  scheduledStartTime?: string;
  actualStartTime?: string;
  actualEndTime?: string;
  lastPausedAt?: string;
  participants: SharedSessionParticipantDto[];
}

export interface SharedSessionSyncEvent {
  eventType: string;
  session: SharedStudySessionDto;
  triggeredByUserId: string;
  timestamp: string;
}

// ─── Real-Time Presence & Shared Session API Helpers ───────────────────────

export const sendHeartbeat = () =>
  apiFetch<void>('/presence/heartbeat', { method: 'POST' });

export const getPartnersPresence = () =>
  apiFetch<UserPresenceDto[]>('/presence/partners');

export const getUserPresence = (userId: string) =>
  apiFetch<UserPresenceDto>(`/presence/${userId}`);

export const sendStudyInvitation = (data: StudyInvitationRequest) =>
  apiFetch<SharedStudySessionDto>('/shared-sessions/invite', {
    method: 'POST',
    body: JSON.stringify(data),
  });

export const acceptStudyInvitation = (sessionId: string) =>
  apiFetch<SharedStudySessionDto>(`/shared-sessions/${sessionId}/accept`, {
    method: 'POST',
  });

export const declineStudyInvitation = (sessionId: string) =>
  apiFetch<SharedStudySessionDto>(`/shared-sessions/${sessionId}/decline`, {
    method: 'POST',
  });

export const pauseSharedSession = (sessionId: string) =>
  apiFetch<SharedStudySessionDto>(`/shared-sessions/${sessionId}/pause`, {
    method: 'POST',
  });

export const resumeSharedSession = (sessionId: string) =>
  apiFetch<SharedStudySessionDto>(`/shared-sessions/${sessionId}/resume`, {
    method: 'POST',
  });

export const finishSharedSession = (sessionId: string) =>
  apiFetch<SharedStudySessionDto>(`/shared-sessions/${sessionId}/finish`, {
    method: 'POST',
  });

export const leaveSharedSession = (sessionId: string) =>
  apiFetch<SharedStudySessionDto>(`/shared-sessions/${sessionId}/leave`, {
    method: 'POST',
  });

export const getSharedSession = (sessionId: string) =>
  apiFetch<SharedStudySessionDto>(`/shared-sessions/${sessionId}`);

// ─── Analytics & Insights Types ────────────────────────────────────────────

export type AnalyticsTimeRange = 'TODAY' | '7D' | '30D' | '90D';

export interface AnalyticsOverviewResponse {
  range: string;
  totalStudySeconds: number;
  completedSessions: number;
  averageSessionDurationSeconds: number;
  completedGoals: number;
  totalGoals: number;
  scheduleAdherencePercentage: number;
  currentStreak: number;
  longestStreak: number;
  sharedStudySeconds: number;
  studyTimeChangePercentage?: number;
  sessionsChangeCount?: number;
  adherenceChangePoints?: number;
}

export interface StudyTrendPointDto {
  date: string;
  dayOfWeek: string;
  studySeconds: number;
  completedSessions: number;
}

export interface StudyTrendResponse {
  range: string;
  totalStudySeconds: number;
  dailyPoints: StudyTrendPointDto[];
}

export interface SubjectAnalyticsItemDto {
  subjectId: string;
  subjectName: string;
  subjectColor: string;
  totalSeconds: number;
  percentage: number;
  sessionsCount: number;
}

export interface SubjectAnalyticsResponse {
  range: string;
  totalStudySeconds: number;
  subjects: SubjectAnalyticsItemDto[];
}

export interface StudySessionAnalyticsResponse {
  range: string;
  totalFocusSeconds: number;
  completedSessions: number;
  cancelledSessions: number;
  averageDurationSeconds: number;
  longestSessionSeconds: number;
  shortestCompletedSessionSeconds: number;
  sessionsPerDay: number;
  sharedSessionsCount: number;
  sharedStudySeconds: number;
}

export interface GoalAnalyticsResponse {
  range: string;
  goalsCreated: number;
  goalsCompleted: number;
  completionRate: number;
  activeGoals: number;
  overdueGoals: number;
  cancelledGoals: number;
}

export interface ScheduleAnalyticsResponse {
  range: string;
  plannedStudySeconds: number;
  completedPlannedStudySeconds: number;
  actualStudySeconds: number;
  completedBlocks: number;
  skippedBlocks: number;
  totalStudyBlocks: number;
  scheduleAdherencePercentage: number;
}

export interface StreakResponse {
  currentStreakDays: number;
  longestStreakDays: number;
  lastStudyDate?: string;
  isStreakActiveToday: boolean;
  qualifyingDaysCount: number;
}

export interface InsightItemDto {
  id: string;
  type: 'IMPROVEMENT' | 'HIGHLIGHT' | 'STREAK' | 'GOAL' | 'SCHEDULE';
  title: string;
  description: string;
  icon: string;
}

export interface InsightResponse {
  insights: InsightItemDto[];
}

export interface PartnerAnalyticsResponse {
  partnerId: string;
  partnerDisplayName: string;
  range: string;
  totalStudySeconds: number;
  completedSessions: number;
  todayFocusSeconds: number;
  todayCompletedSessions: number;
  todayAdherencePercentage?: number;
  currentStreak: number;
}

// ─── Analytics API Helpers ─────────────────────────────────────────────────

export const getAnalyticsOverview = (range = '7D') =>
  apiFetch<AnalyticsOverviewResponse>(`/analytics/overview?range=${range}`);

export const getStudyTrend = (range = '7D') =>
  apiFetch<StudyTrendResponse>(`/analytics/study-trend?range=${range}`);

export const getSubjectAnalytics = (range = '30D') =>
  apiFetch<SubjectAnalyticsResponse>(`/analytics/subjects?range=${range}`);

export const getSessionAnalytics = (range = '30D') =>
  apiFetch<StudySessionAnalyticsResponse>(`/analytics/sessions?range=${range}`);

export const getGoalAnalytics = (range = '30D') =>
  apiFetch<GoalAnalyticsResponse>(`/analytics/goals?range=${range}`);

export const getScheduleAnalytics = (range = '7D') =>
  apiFetch<ScheduleAnalyticsResponse>(`/analytics/schedule?range=${range}`);

export const getStudyStreak = () =>
  apiFetch<StreakResponse>('/analytics/streak');

export const getInsights = (range = '30D') =>
  apiFetch<InsightResponse>(`/analytics/insights?range=${range}`);

export const getPartnerAnalytics = (partnerId: string, range = '30D') =>
  apiFetch<PartnerAnalyticsResponse>(`/analytics/partner/${partnerId}?range=${range}`);

// ─── Notification & Activity Types ──────────────────────────────────────────

export type NotificationType =
  | 'PARTNER_REQUEST'
  | 'PARTNER_ACCEPTED'
  | 'PARTNER_REMOVED'
  | 'STUDY_INVITATION'
  | 'STUDY_STARTED'
  | 'STUDY_PAUSED'
  | 'STUDY_COMPLETED'
  | 'GOAL_REMINDER'
  | 'GOAL_COMPLETED'
  | 'SCHEDULE_REMINDER'
  | 'SCHEDULE_COMPLETED'
  | 'SCHEDULE_SKIPPED'
  | 'STREAK_MILESTONE'
  | 'ENCOURAGEMENT';

export interface NotificationDto {
  id: string;
  type: NotificationType;
  title: string;
  message: string;
  actorId?: string;
  actorDisplayName?: string;
  referenceId?: string;
  referenceType?: string;
  read: boolean;
  readAt?: string;
  createdAt: string;
}

export interface UnreadCountDto {
  unreadCount: number;
}

export type ActivityEventType =
  | 'FOCUS_SESSION_COMPLETED'
  | 'GOAL_COMPLETED'
  | 'SCHEDULE_COMPLETED'
  | 'SCHEDULE_SKIPPED'
  | 'PARTNER_CONNECTED'
  | 'SHARED_SESSION_COMPLETED'
  | 'STREAK_MILESTONE'
  | 'STUDY_MILESTONE';

export interface ActivityEventDto {
  id: string;
  userId: string;
  actorId?: string;
  actorDisplayName?: string;
  eventType: ActivityEventType;
  description: string;
  entityType?: string;
  entityId?: string;
  metadata?: string;
  createdAt: string;
}

// ─── Notification API Helpers ──────────────────────────────────────────────

export const getNotifications = (unreadOnly = false, page = 0, size = 20) =>
  apiFetch<{ content: NotificationDto[]; totalElements: number; totalPages: number }>(
    `/notifications?unread=${unreadOnly}&page=${page}&size=${size}`
  );

export const getUnreadNotificationCount = () =>
  apiFetch<UnreadCountDto>('/notifications/unread-count');

export const markNotificationAsRead = (id: string) =>
  apiFetch<NotificationDto>(`/notifications/${id}/read`, {
    method: 'POST',
  });

export const markAllNotificationsAsRead = () =>
  apiFetch<{ markedReadCount: number }>('/notifications/read-all', {
    method: 'POST',
  });

export const deleteNotification = (id: string) =>
  apiFetch<void>(`/notifications/${id}`, {
    method: 'DELETE',
  });

// ─── Activity API Helpers ──────────────────────────────────────────────────

export const getUserActivity = (
  type?: string,
  startDate?: string,
  endDate?: string,
  page = 0,
  size = 20
) => {
  const params = new URLSearchParams();
  if (type) params.append('type', type);
  if (startDate) params.append('startDate', startDate);
  if (endDate) params.append('endDate', endDate);
  params.append('page', page.toString());
  params.append('size', size.toString());

  return apiFetch<{ content: ActivityEventDto[]; totalElements: number; totalPages: number }>(
    `/activity?${params.toString()}`
  );
};

export const getRecentActivities = (limit = 5) =>
  apiFetch<ActivityEventDto[]>(`/activity/recent?limit=${limit}`);

export const getPartnerActivity = (partnerId: string, page = 0, size = 20) =>
  apiFetch<{ content: ActivityEventDto[]; totalElements: number; totalPages: number }>(
    `/activity/partner/${partnerId}?page=${page}&size=${size}`
  );

// ─── Daily Planning & Smart Reminders Types ─────────────────────────────────

export interface NextActivityDto {
  type: 'CURRENT_STUDY' | 'UPCOMING_STUDY' | 'OVERDUE_GOAL' | 'UPCOMING_ACTIVITY' | 'COMPLETED_ALL' | 'NO_SCHEDULE';
  title: string;
  subjectName?: string;
  subjectColor?: string;
  startTime?: string;
  endTime?: string;
  durationMinutes: number;
  entityId?: string;
  actionType: 'START_FOCUS' | 'OPEN_FOCUS' | 'OPEN_GOALS' | 'PLAN_SCHEDULE' | 'NONE';
  reason: string;
}

export interface TodayPlanResponse {
  date: string;
  nextActivity: NextActivityDto;
  upcomingStudyBlocks: DailyScheduleResponse[];
  todayGoals: GoalResponse[];
  plannedStudyMinutes: number;
  completedStudyMinutes: number;
  remainingPlannedStudyMinutes: number;
  adherencePercentage: number;
  missedBlocksCount: number;
  activeSession?: StudySessionResponse;
}

export interface DailyBriefingResponse {
  date: string;
  plannedStudyMinutes: number;
  completedStudyMinutes: number;
  remainingStudyMinutes: number;
  totalGoals: number;
  completedGoals: number;
  nextActivityTitle: string;
  nextActivityTime: string;
  nextActivityAction: string;
  adherencePercentage: number;
}

export interface RescheduleDailyRequest {
  scheduleDate?: string;
  startTime: string;
  endTime: string;
}

export interface ReminderPreferencesDto {
  id: string;
  scheduleRemindersEnabled: boolean;
  goalRemindersEnabled: boolean;
  dailySummaryEnabled: boolean;
  streakRemindersEnabled: boolean;
  quietHoursEnabled: boolean;
  quietHoursStart: string;
  quietHoursEnd: string;
}

export interface ReminderPreferencesUpdateRequest {
  scheduleRemindersEnabled?: boolean;
  goalRemindersEnabled?: boolean;
  dailySummaryEnabled?: boolean;
  streakRemindersEnabled?: boolean;
  quietHoursEnabled?: boolean;
  quietHoursStart?: string;
  quietHoursEnd?: string;
}

// ─── Planning API Helpers ───────────────────────────────────────────────────

export const getTodayPlan = (date?: string) =>
  apiFetch<TodayPlanResponse>(date ? `/planning/today?date=${date}` : '/planning/today');

export const getTodayPlanSummary = (date?: string) =>
  apiFetch<DailyBriefingResponse>(date ? `/planning/today/summary?date=${date}` : '/planning/today/summary');

export const rescheduleDailySchedule = (id: string, req: RescheduleDailyRequest) =>
  apiFetch<DailyScheduleResponse>(`/planning/reschedule/${id}`, {
    method: 'POST',
    body: JSON.stringify(req),
  });

// ─── Reminder Preferences API Helpers ───────────────────────────────────────

export const getReminderPreferences = () =>
  apiFetch<ReminderPreferencesDto>('/reminders/preferences');

export const updateReminderPreferences = (req: ReminderPreferencesUpdateRequest) =>
  apiFetch<ReminderPreferencesDto>('/reminders/preferences', {
    method: 'PUT',
    body: JSON.stringify(req),
  });







