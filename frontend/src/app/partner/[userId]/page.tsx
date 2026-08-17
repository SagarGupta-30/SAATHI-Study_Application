'use client';

import React, { useState, useEffect, useCallback } from 'react';
import Link from 'next/link';
import { useParams, useRouter } from 'next/navigation';
import { AppLayout } from '@/components/layout/AppLayout';
import { useWebSocket } from '@/lib/websocket/WebSocketContext';
import {
  PartnerDetailResponse,
  DailyScheduleResponse,
  SubjectDto,
  ActivityType,
  ActivityEventDto,
  getPartnerDetail,
  getPartnerSchedule,
  getPartnerActivity,
  removePartner,
  getSubjects,
  sendStudyInvitation
} from '@/lib/api/client';
import {
  Users,
  Clock,
  Calendar,
  Sparkles,
  Target,
  Building,
  TrendingUp,
  Lock,
  ChevronLeft,
  ChevronRight,
  ArrowLeft,
  Trash2,
  Loader2,
  AlertCircle,
  Play,
  CheckCircle2,
  X,
  Activity,
  Flame
} from 'lucide-react';

const ACTIVITY_CONFIG: Record<ActivityType, { label: string; style: string }> = {
  STUDY: { label: 'Study', style: 'bg-indigo-950 text-indigo-300 border-indigo-800' },
  CLASS: { label: 'Class', style: 'bg-purple-950 text-purple-300 border-purple-800' },
  ASSIGNMENT: { label: 'Assignment', style: 'bg-amber-950 text-amber-300 border-amber-800' },
  BREAK: { label: 'Break', style: 'bg-emerald-950 text-emerald-300 border-emerald-800' },
  MEAL: { label: 'Meal', style: 'bg-orange-950 text-orange-300 border-orange-800' },
  EXERCISE: { label: 'Exercise', style: 'bg-rose-950 text-rose-300 border-rose-800' },
  SLEEP: { label: 'Sleep', style: 'bg-blue-950 text-blue-300 border-blue-800' },
  PERSONAL: { label: 'Personal', style: 'bg-teal-950 text-teal-300 border-teal-800' },
  OTHER: { label: 'Other', style: 'bg-slate-800 text-gray-300 border-slate-700' },
};

export default function PartnerProfilePage() {
  const params = useParams();
  const router = useRouter();
  const userId = params?.userId as string;
  const { getPartnerPresence } = useWebSocket();

  const [partner, setPartner] = useState<PartnerDetailResponse | null>(null);
  const [selectedDate, setSelectedDate] = useState<string>(new Date().toISOString().split('T')[0]);
  const [schedule, setSchedule] = useState<DailyScheduleResponse[]>([]);
  const [schedulePrivate, setSchedulePrivate] = useState<boolean>(false);
  const [subjects, setSubjects] = useState<SubjectDto[]>([]);
  const [partnerActivities, setPartnerActivities] = useState<ActivityEventDto[]>([]);

  // Start Together Modal
  const [isInviteModalOpen, setIsInviteModalOpen] = useState<boolean>(false);
  const [selectedSubjectId, setSelectedSubjectId] = useState<string>('');
  const [durationMinutes, setDurationMinutes] = useState<number>(25);
  const [objective, setObjective] = useState<string>('');
  const [isInviting, setIsInviting] = useState<boolean>(false);

  const [isLoading, setIsLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);

  const presence = getPartnerPresence(userId);

  const loadPartnerData = useCallback(async () => {
    if (!userId) return;
    setIsLoading(true);
    setError(null);
    try {
      const [res, sRes, actRes] = await Promise.all([
        getPartnerDetail(userId),
        getSubjects(),
        getPartnerActivity(userId, 0, 5).catch(() => ({ data: { content: [] } })),
      ]);
      setPartner(res.data);
      setSubjects(sRes.data || []);
      setPartnerActivities(actRes.data?.content || []);
      if (sRes.data && sRes.data.length > 0) {
        setSelectedSubjectId(sRes.data[0].id);
      }

      if (res.data.scheduleVisibility !== 'PRIVATE') {
        try {
          const schedRes = await getPartnerSchedule(userId, selectedDate);
          setSchedule(schedRes.data || []);
          setSchedulePrivate(false);
        } catch {
          setSchedulePrivate(true);
        }
      } else {
        setSchedulePrivate(true);
      }
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to load partner details');
    } finally {
      setIsLoading(false);
    }
  }, [userId, selectedDate]);

  useEffect(() => {
    loadPartnerData();
  }, [loadPartnerData]);

  const changeDateBy = (offset: number) => {
    const d = new Date(selectedDate);
    d.setDate(d.getDate() + offset);
    setSelectedDate(d.toISOString().split('T')[0]);
  };

  const handleDisconnect = async () => {
    if (!partner) return;
    if (!window.confirm(`Disconnect study partnership with ${partner.displayName}?`)) return;
    try {
      await removePartner(userId);
      router.push('/partner');
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to disconnect partner');
    }
  };

  const handleStartTogether = async () => {
    if (!partner) return;
    setIsInviting(true);
    setError(null);
    try {
      const res = await sendStudyInvitation({
        partnerId: userId,
        subjectId: selectedSubjectId || undefined,
        plannedDurationSeconds: durationMinutes * 60,
        objective: objective.trim() || undefined,
      });
      setIsInviteModalOpen(false);
      router.push(`/focus/shared/${res.data.id}`);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to send study invitation');
    } finally {
      setIsInviting(false);
    }
  };

  const formatSeconds = (sec?: number) => {
    if (!sec || sec <= 0) return '0h 0m';
    const hrs = Math.floor(sec / 3600);
    const mins = Math.floor((sec % 3600) / 60);
    if (hrs > 0 && mins > 0) return `${hrs}h ${mins}m`;
    if (hrs > 0) return `${hrs}h`;
    return `${mins}m`;
  };

  const formatTimeRange = (start: string, end: string) => {
    return `${start.substring(0, 5)} – ${end.substring(0, 5)}`;
  };

  const isToday = selectedDate === new Date().toISOString().split('T')[0];
  const dateFormatted = new Date(selectedDate + 'T00:00:00').toLocaleDateString(undefined, {
    weekday: 'short',
    month: 'short',
    day: 'numeric',
  });

  return (
    <AppLayout>
      <div className="space-y-8 max-w-5xl mx-auto">
        {/* Back Link */}
        <Link
          href="/partner"
          className="inline-flex items-center space-x-1.5 text-xs font-semibold text-gray-400 hover:text-white transition-colors"
        >
          <ArrowLeft className="w-3.5 h-3.5" />
          <span>Back to Study Partners</span>
        </Link>

        {error && (
          <div className="bg-rose-950/60 border border-rose-800/60 rounded-xl p-4 flex items-center space-x-3 text-xs text-rose-300">
            <AlertCircle className="w-4 h-4 shrink-0" />
            <span>{error}</span>
          </div>
        )}

        {isLoading ? (
          <div className="min-h-[400px] flex items-center justify-center text-gray-400">
            <Loader2 className="w-6 h-6 animate-spin text-indigo-500 mr-2" />
            <span className="text-sm">Loading partner details...</span>
          </div>
        ) : !partner ? (
          <div className="bg-slate-900 border border-slate-800 rounded-2xl p-12 text-center text-gray-400">
            Partner not found or not connected.
          </div>
        ) : (
          <div className="space-y-6">
            {/* Profile Header Card */}
            <div className="bg-slate-900 border border-slate-800 rounded-2xl p-6 sm:p-8 flex flex-col sm:flex-row sm:items-center justify-between gap-6 shadow-xl">
              <div className="flex items-center space-x-5">
                <div className="relative">
                  <div className="w-16 h-16 rounded-2xl bg-indigo-950 border border-indigo-800 flex items-center justify-center text-indigo-300 font-extrabold text-xl shrink-0">
                    {partner.firstName?.[0] || ''}
                    {partner.lastName?.[0] || partner.displayName[0]}
                  </div>
                  <span
                    className={`absolute -bottom-1 -right-1 w-4 h-4 rounded-full border-2 border-slate-900 ${
                      presence?.status === 'STUDYING'
                        ? 'bg-emerald-400 animate-pulse'
                        : presence?.status === 'ONLINE'
                        ? 'bg-emerald-500'
                        : presence?.status === 'PAUSED'
                        ? 'bg-amber-500'
                        : 'bg-gray-600'
                    }`}
                  />
                </div>
                <div className="space-y-1">
                  <div className="flex items-center space-x-2">
                    <h3 className="text-xl font-bold text-white tracking-tight">{partner.displayName}</h3>
                    <span className="text-[10px] font-bold px-2 py-0.5 rounded-full border bg-emerald-950 text-emerald-300 border-emerald-800">
                      Study Partner
                    </span>
                  </div>
                  <p className="text-xs text-gray-400">
                    {partner.firstName} {partner.lastName}
                  </p>
                  {partner.institution && (
                    <div className="flex items-center space-x-1.5 text-xs text-gray-400 pt-0.5">
                      <Building className="w-3.5 h-3.5 text-gray-500" />
                      <span>{partner.institution}</span>
                    </div>
                  )}
                </div>
              </div>

              <div className="flex flex-col sm:items-end space-y-3 shrink-0">
                {/* Start Together & Presence */}
                <div className="flex items-center space-x-2.5">
                  <button
                    onClick={() => setIsInviteModalOpen(true)}
                    className="inline-flex items-center space-x-1.5 bg-indigo-600 hover:bg-indigo-500 text-white font-bold text-xs px-4 py-2 rounded-xl transition-all shadow-md shadow-indigo-600/30 cursor-pointer"
                  >
                    <Play className="w-3.5 h-3.5 fill-current" />
                    <span>Start Together</span>
                  </button>

                  {presence?.status === 'STUDYING' ? (
                    <div className="inline-flex items-center space-x-1.5 px-3 py-2 rounded-xl bg-emerald-950/80 border border-emerald-800/80 text-xs font-bold text-emerald-300">
                      <span className="w-2 h-2 rounded-full bg-emerald-400 animate-pulse" />
                      <span>Focusing on {presence.currentSubjectName || 'Study'}</span>
                    </div>
                  ) : presence?.status === 'PAUSED' ? (
                    <div className="inline-flex items-center space-x-1.5 px-3 py-2 rounded-xl bg-amber-950/80 border border-amber-800/80 text-xs font-bold text-amber-300">
                      <span>Paused</span>
                    </div>
                  ) : presence?.status === 'ONLINE' ? (
                    <div className="inline-flex items-center space-x-1.5 px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-xs font-semibold text-emerald-400">
                      <span>● Online</span>
                    </div>
                  ) : (
                    <div className="inline-flex items-center space-x-1.5 px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-xs font-semibold text-gray-500">
                      <span>○ Offline</span>
                    </div>
                  )}
                </div>

                <button
                  onClick={handleDisconnect}
                  className="text-xs text-gray-500 hover:text-rose-400 flex items-center space-x-1 transition-colors cursor-pointer"
                >
                  <Trash2 className="w-3.5 h-3.5" />
                  <span>Disconnect Partner</span>
                </button>
              </div>
            </div>

            {/* Today's Stats & Accountability */}
            <div className="space-y-3">
              <h4 className="text-sm font-bold text-white tracking-tight">Today&apos;s Focus & Accountability</h4>
              {partner.statsVisibility === 'PRIVATE' ? (
                <div className="bg-slate-900/50 border border-slate-800 rounded-xl p-6 flex items-center space-x-3 text-xs text-gray-400">
                  <Lock className="w-4 h-4 text-gray-500 shrink-0" />
                  <span>{partner.displayName} has set their study statistics to Private.</span>
                </div>
              ) : (
                <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
                  <div className="bg-slate-900 border border-slate-800 rounded-xl p-5 space-y-1.5">
                    <div className="flex items-center justify-between text-xs text-gray-400">
                      <span>Today Study Time</span>
                      <Clock className="w-4 h-4 text-indigo-400" />
                    </div>
                    <div className="text-2xl font-bold text-white">
                      {formatSeconds(partner.todayFocusSeconds)}
                    </div>
                  </div>

                  <div className="bg-slate-900 border border-slate-800 rounded-xl p-5 space-y-1.5">
                    <div className="flex items-center justify-between text-xs text-gray-400">
                      <span>Completed Sessions</span>
                      <Sparkles className="w-4 h-4 text-emerald-400" />
                    </div>
                    <div className="text-2xl font-bold text-emerald-400">
                      {partner.todayCompletedSessions || 0}
                    </div>
                  </div>

                  <div className="bg-slate-900 border border-slate-800 rounded-xl p-5 space-y-1.5">
                    <div className="flex items-center justify-between text-xs text-gray-400">
                      <span>Schedule Adherence</span>
                      <TrendingUp className="w-4 h-4 text-indigo-400" />
                    </div>
                    <div className="text-2xl font-bold text-white">
                      {partner.todayAdherencePercentage !== undefined
                        ? `${partner.todayAdherencePercentage}%`
                        : '—'}
                    </div>
                  </div>

                  <div className="bg-slate-900 border border-slate-800 rounded-xl p-5 space-y-1.5">
                    <div className="flex items-center justify-between text-xs text-gray-400">
                      <span>Completed Goals</span>
                      <Calendar className="w-4 h-4 text-indigo-400" />
                    </div>
                    <div className="text-2xl font-bold text-white">
                      {partner.todayCompletedGoals || 0}
                    </div>
                  </div>
                </div>
              )}
            </div>

            {/* Daily Schedule View */}
            <div className="space-y-4">
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                <h4 className="text-sm font-bold text-white tracking-tight">Daily Schedule</h4>

                {/* Date Controls */}
                <div className="flex items-center space-x-2 bg-slate-900 border border-slate-800 rounded-xl p-1">
                  <button
                    onClick={() => changeDateBy(-1)}
                    className="p-1.5 text-gray-400 hover:text-white rounded-lg hover:bg-slate-800 transition-colors"
                  >
                    <ChevronLeft className="w-4 h-4" />
                  </button>

                  <span className="text-xs font-semibold text-white px-2">
                    {dateFormatted} {isToday ? '(Today)' : ''}
                  </span>

                  <button
                    onClick={() => changeDateBy(1)}
                    className="p-1.5 text-gray-400 hover:text-white rounded-lg hover:bg-slate-800 transition-colors"
                  >
                    <ChevronRight className="w-4 h-4" />
                  </button>
                </div>
              </div>

              {schedulePrivate ? (
                <div className="bg-slate-900/50 border border-slate-800 rounded-2xl p-12 text-center space-y-3">
                  <Lock className="w-8 h-8 text-gray-600 mx-auto" />
                  <h5 className="text-sm font-bold text-white">Schedule is Private</h5>
                  <p className="text-xs text-gray-500 max-w-sm mx-auto">
                    {partner.displayName} has configured their daily schedule privacy to Private.
                  </p>
                </div>
              ) : schedule.length === 0 ? (
                <div className="bg-slate-900/50 border border-slate-800 rounded-2xl p-12 text-center text-gray-500 text-xs">
                  No schedule entries planned for {dateFormatted}.
                </div>
              ) : (
                <div className="space-y-2">
                  {schedule.map((entry) => {
                    const actCfg = ACTIVITY_CONFIG[entry.activityType] || ACTIVITY_CONFIG.OTHER;
                    return (
                      <div
                        key={entry.id}
                        className="bg-slate-900 border border-slate-800 rounded-xl p-4 flex items-center justify-between gap-4"
                      >
                        <div className="flex items-center space-x-4 min-w-0">
                          <div className="font-mono text-xs font-semibold text-gray-400 shrink-0 w-28">
                            {formatTimeRange(entry.startTime, entry.endTime)}
                          </div>
                          <div className="min-w-0 space-y-0.5">
                            <div className="flex items-center space-x-2">
                              <h5 className="text-xs font-bold text-white truncate">{entry.title}</h5>
                              <span
                                className={`text-[10px] font-bold px-2 py-0.2 rounded-md border ${actCfg.style}`}
                              >
                                {actCfg.label}
                              </span>
                              {entry.subject && (
                                <span
                                  className="text-[10px] font-bold px-2 py-0.2 rounded-md border"
                                  style={{
                                    backgroundColor: `${entry.subject.colorCode || '#4F46E5'}20`,
                                    borderColor: `${entry.subject.colorCode || '#4F46E5'}60`,
                                    color: entry.subject.colorCode || '#A5B4FC',
                                  }}
                                >
                                  {entry.subject.name}
                                </span>
                              )}
                            </div>
                          </div>
                        </div>

                        <div className="shrink-0">
                          <span
                            className={`text-[10px] font-bold px-2.5 py-1 rounded-lg border ${
                              entry.status === 'COMPLETED'
                                ? 'bg-emerald-950 text-emerald-300 border-emerald-800'
                                : entry.status === 'IN_PROGRESS'
                                ? 'bg-indigo-950 text-indigo-300 border-indigo-800 animate-pulse'
                                : entry.status === 'SKIPPED' || entry.status === 'CANCELLED'
                                ? 'bg-rose-950 text-rose-300 border-rose-800'
                                : 'bg-slate-800 text-gray-400 border-slate-700'
                            }`}
                          >
                            {entry.status}
                          </span>
                        </div>
                      </div>
                    );
                  })}
                </div>
              )}
            </div>

            {/* PARTNER RECENT ACTIVITY SECTION */}
            {partnerActivities.length > 0 && (
              <div className="bg-slate-900 border border-slate-800 rounded-3xl p-6 sm:p-8 space-y-4 shadow-xl">
                <div className="flex items-center space-x-2">
                  <Activity className="w-5 h-5 text-indigo-400" />
                  <h4 className="text-base font-bold text-white tracking-tight">
                    Recent Study Milestones
                  </h4>
                </div>
                <div className="divide-y divide-slate-800/80 bg-slate-950/40 rounded-2xl border border-slate-800/60 overflow-hidden">
                  {partnerActivities.map((act) => (
                    <div key={act.id} className="p-4 flex items-center justify-between gap-4">
                      <div className="flex items-center space-x-3 min-w-0">
                        <div className="w-2 h-2 rounded-full bg-indigo-500 shrink-0" />
                        <p className="text-xs font-medium text-gray-300 truncate">{act.description}</p>
                      </div>
                      <span className="text-[10px] text-gray-500 font-mono shrink-0">
                        {new Date(act.createdAt).toLocaleDateString(undefined, {
                          month: 'short',
                          day: 'numeric',
                        })}
                      </span>
                    </div>
                  ))}
                </div>
              </div>
            )}

            {/* START TOGETHER MODAL */}
            {isInviteModalOpen && (
              <div className="fixed inset-0 z-50 bg-black/70 backdrop-blur-sm flex items-center justify-center p-4">
                <div className="bg-slate-900 border border-slate-800 rounded-3xl p-6 sm:p-8 max-w-md w-full space-y-6 shadow-2xl animate-in zoom-in-95">
                  <div className="flex items-center justify-between">
                    <div className="flex items-center space-x-3">
                      <div className="w-10 h-10 rounded-2xl bg-indigo-950 border border-indigo-800 flex items-center justify-center text-indigo-400">
                        <Sparkles className="w-5 h-5" />
                      </div>
                      <div>
                        <span className="text-[10px] font-extrabold uppercase tracking-wider text-indigo-400">
                          Start Together
                        </span>
                        <h3 className="text-base font-bold text-white">
                          Study with {partner.displayName}
                        </h3>
                      </div>
                    </div>
                    <button
                      onClick={() => setIsInviteModalOpen(false)}
                      className="text-gray-500 hover:text-white p-1 rounded-lg"
                    >
                      <X className="w-5 h-5" />
                    </button>
                  </div>

                  <div className="space-y-4">
                    {/* Subject Selector */}
                    <div className="space-y-1.5">
                      <label className="text-xs font-semibold text-gray-300">Choose Subject</label>
                      {subjects.length === 0 ? (
                        <p className="text-xs text-amber-400">No subjects found. Create a subject in Subjects tab first.</p>
                      ) : (
                        <select
                          value={selectedSubjectId}
                          onChange={(e) => setSelectedSubjectId(e.target.value)}
                          className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3.5 py-2.5 text-xs text-white focus:border-indigo-500 focus:outline-none"
                        >
                          {subjects.map((sub) => (
                            <option key={sub.id} value={sub.id}>
                              {sub.name} {sub.code ? `(${sub.code})` : ''}
                            </option>
                          ))}
                        </select>
                      )}
                    </div>

                    {/* Duration */}
                    <div className="space-y-1.5">
                      <label className="text-xs font-semibold text-gray-300">Focus Duration</label>
                      <div className="grid grid-cols-4 gap-2">
                        {[25, 45, 50, 60].map((mins) => (
                          <button
                            key={mins}
                            type="button"
                            onClick={() => setDurationMinutes(mins)}
                            className={`text-xs font-bold py-2 rounded-xl border transition-all cursor-pointer ${
                              durationMinutes === mins
                                ? 'bg-indigo-600 text-white border-indigo-500'
                                : 'bg-slate-950 text-gray-400 border-slate-800 hover:text-white'
                            }`}
                          >
                            {mins}m
                          </button>
                        ))}
                      </div>
                    </div>

                    {/* Objective */}
                    <div className="space-y-1.5">
                      <label className="text-xs font-semibold text-gray-300">Session Objective (Optional)</label>
                      <input
                        type="text"
                        value={objective}
                        onChange={(e) => setObjective(e.target.value)}
                        placeholder="e.g. Solve problem set #3"
                        className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3.5 py-2.5 text-xs text-white placeholder-gray-500 focus:border-indigo-500 focus:outline-none"
                      />
                    </div>
                  </div>

                  <div className="flex items-center space-x-3 pt-2">
                    <button
                      onClick={() => setIsInviteModalOpen(false)}
                      className="flex-1 bg-slate-800 hover:bg-slate-700 text-gray-300 font-semibold text-xs py-3 rounded-xl transition-colors cursor-pointer"
                    >
                      Cancel
                    </button>
                    <button
                      onClick={handleStartTogether}
                      disabled={isInviting || subjects.length === 0}
                      className="flex-1 bg-indigo-600 hover:bg-indigo-500 text-white font-bold text-xs py-3 rounded-xl transition-all shadow-lg shadow-indigo-600/30 flex items-center justify-center space-x-1.5 cursor-pointer disabled:opacity-50"
                    >
                      {isInviting ? (
                        <Loader2 className="w-4 h-4 animate-spin mr-1" />
                      ) : (
                        <Play className="w-3.5 h-3.5 fill-current" />
                      )}
                      <span>Send Invitation</span>
                    </button>
                  </div>
                </div>
              </div>
            )}
          </div>
        )}
      </div>
    </AppLayout>
  );
}
