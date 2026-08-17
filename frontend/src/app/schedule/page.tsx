'use client';

import React, { useState, useEffect, useCallback, Suspense } from 'react';
import Link from 'next/link';
import { useRouter, useSearchParams } from 'next/navigation';
import { AppLayout } from '@/components/layout/AppLayout';
import {
  DailyScheduleResponse,
  DailyScheduleSummaryResponse,
  DailyScheduleRequest,
  ActivityType,
  ScheduleStatus,
  SubjectDto,
  GoalResponse,
  getDailySchedule,
  createDailySchedule,
  updateDailySchedule,
  deleteDailySchedule,
  startDailySchedule,
  completeDailySchedule,
  skipDailySchedule,
  cancelDailySchedule,
  getSubjects,
  getActiveGoals
} from '@/lib/api/client';
import {
  Calendar,
  Clock,
  Plus,
  ChevronLeft,
  ChevronRight,
  Play,
  CheckCircle2,
  XCircle,
  SkipForward,
  Trash2,
  Edit3,
  Loader2,
  AlertCircle,
  Sparkles,
  BookMarked,
  Target,
  X,
  Save,
  Check,
  TrendingUp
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

const STATUS_CONFIG: Record<ScheduleStatus, { label: string; icon: React.ElementType; style: string }> = {
  PLANNED: { label: 'Planned', icon: Clock, style: 'bg-slate-800 text-gray-300 border-slate-700' },
  IN_PROGRESS: { label: 'In Progress', icon: Play, style: 'bg-indigo-950 text-indigo-300 border-indigo-800' },
  COMPLETED: { label: 'Completed', icon: CheckCircle2, style: 'bg-emerald-950 text-emerald-300 border-emerald-800' },
  SKIPPED: { label: 'Skipped', icon: SkipForward, style: 'bg-amber-950 text-amber-300 border-amber-800' },
  CANCELLED: { label: 'Cancelled', icon: XCircle, style: 'bg-rose-950 text-rose-300 border-rose-800' },
};

function DailyScheduleContent() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const dateParam = searchParams.get('date');

  const [selectedDate, setSelectedDate] = useState<string>(
    dateParam || new Date().toISOString().split('T')[0]
  );

  const [schedules, setSchedules] = useState<DailyScheduleResponse[]>([]);
  const [summary, setSummary] = useState<DailyScheduleSummaryResponse | null>(null);
  const [subjects, setSubjects] = useState<SubjectDto[]>([]);
  const [goals, setGoals] = useState<GoalResponse[]>([]);

  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);

  // Add / Edit Modal
  const [showModal, setShowModal] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [form, setForm] = useState<{
    title: string;
    activityType: ActivityType;
    startTime: string;
    endTime: string;
    subjectId: string;
    goalId: string;
    notes: string;
  }>({
    title: '',
    activityType: 'STUDY',
    startTime: '09:00',
    endTime: '10:00',
    subjectId: '',
    goalId: '',
    notes: '',
  });
  const [formErrors, setFormErrors] = useState<Record<string, string>>({});
  const [isSubmitting, setIsSubmitting] = useState(false);

  const fetchSchedule = useCallback(async () => {
    setIsLoading(true);
    setError(null);
    try {
      const res = await getDailySchedule(selectedDate);
      setSchedules(res.data.schedules || []);
      setSummary(res.data.summary || null);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to load schedule');
    } finally {
      setIsLoading(false);
    }
  }, [selectedDate]);

  useEffect(() => {
    fetchSchedule();
  }, [fetchSchedule]);

  useEffect(() => {
    getSubjects().then((r) => setSubjects(r.data || [])).catch(() => {});
    getActiveGoals().then((r) => setGoals(r.data || [])).catch(() => {});
  }, []);

  const changeDateBy = (offset: number) => {
    const d = new Date(selectedDate);
    d.setDate(d.getDate() + offset);
    const newDateStr = d.toISOString().split('T')[0];
    setSelectedDate(newDateStr);
  };

  const setToday = () => {
    setSelectedDate(new Date().toISOString().split('T')[0]);
  };

  const formatMinutes = (minutes: number) => {
    const hrs = Math.floor(minutes / 60);
    const mins = minutes % 60;
    if (hrs > 0 && mins > 0) return `${hrs}h ${mins}m`;
    if (hrs > 0) return `${hrs}h`;
    return `${mins}m`;
  };

  const formatTimeRange = (start: string, end: string) => {
    const s = start.substring(0, 5);
    const e = end.substring(0, 5);
    return `${s} – ${e}`;
  };

  const validateForm = (): boolean => {
    const errs: Record<string, string> = {};
    if (!form.title.trim()) errs.title = 'Title is required';
    if (!form.startTime) errs.startTime = 'Start time is required';
    if (!form.endTime) errs.endTime = 'End time is required';
    if (form.startTime && form.endTime && form.startTime >= form.endTime) {
      errs.endTime = 'End time must be after start time';
    }
    setFormErrors(errs);
    return Object.keys(errs).length === 0;
  };

  const openCreateModal = () => {
    setEditingId(null);
    setForm({
      title: '',
      activityType: 'STUDY',
      startTime: '09:00',
      endTime: '10:00',
      subjectId: '',
      goalId: '',
      notes: '',
    });
    setFormErrors({});
    setActionError(null);
    setShowModal(true);
  };

  const openEditModal = (item: DailyScheduleResponse) => {
    setEditingId(item.id);
    setForm({
      title: item.title,
      activityType: item.activityType,
      startTime: item.startTime.substring(0, 5),
      endTime: item.endTime.substring(0, 5),
      subjectId: item.subject?.id || '',
      goalId: item.goalId || '',
      notes: item.notes || '',
    });
    setFormErrors({});
    setActionError(null);
    setShowModal(true);
  };

  const handleSaveActivity = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!validateForm()) return;
    setIsSubmitting(true);
    setActionError(null);
    try {
      const payload: DailyScheduleRequest = {
        scheduleDate: selectedDate,
        title: form.title.trim(),
        activityType: form.activityType,
        startTime: form.startTime,
        endTime: form.endTime,
        subjectId: form.subjectId || undefined,
        goalId: form.goalId || undefined,
        notes: form.notes.trim() || undefined,
      };

      if (editingId) {
        await updateDailySchedule(editingId, payload);
      } else {
        await createDailySchedule(payload);
      }
      setShowModal(false);
      fetchSchedule();
    } catch (err: unknown) {
      setActionError(err instanceof Error ? err.message : 'Failed to save activity');
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleAction = async (id: string, action: 'start' | 'complete' | 'skip' | 'cancel' | 'delete') => {
    if (action === 'delete' && !window.confirm('Delete this scheduled activity?')) return;
    setActionError(null);
    try {
      if (action === 'start') await startDailySchedule(id);
      else if (action === 'complete') await completeDailySchedule(id);
      else if (action === 'skip') await skipDailySchedule(id);
      else if (action === 'cancel') await cancelDailySchedule(id);
      else await deleteDailySchedule(id);
      fetchSchedule();
    } catch (err: unknown) {
      setActionError(err instanceof Error ? err.message : `Failed to ${action} activity`);
    }
  };

  const isToday = selectedDate === new Date().toISOString().split('T')[0];
  const dateFormatted = new Date(selectedDate + 'T00:00:00').toLocaleDateString(undefined, {
    weekday: 'long',
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  });

  return (
    <AppLayout>
      <div className="space-y-8 max-w-6xl mx-auto">
        {/* Header & Tabs */}
        <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
          <div className="space-y-1">
            <h2 className="text-2xl font-bold text-white tracking-tight">Schedule & Timetable</h2>
            <p className="text-xs text-gray-400">Plan your day with purpose. Track planned vs actual study time.</p>
          </div>
          <div className="flex items-center space-x-3">
            <div className="flex bg-slate-900 border border-slate-800 rounded-xl p-1">
              <Link
                href="/schedule"
                className="text-xs font-bold px-4 py-2 rounded-lg bg-indigo-600 text-white shadow-sm transition-all"
              >
                Daily Schedule
              </Link>
              <Link
                href="/schedule/timetable"
                className="text-xs font-semibold px-4 py-2 rounded-lg text-gray-400 hover:text-white transition-all"
              >
                Weekly Timetable
              </Link>
            </div>
            <button
              onClick={openCreateModal}
              className="inline-flex items-center space-x-2 bg-indigo-600 hover:bg-indigo-500 text-white font-bold text-xs px-4 py-3 rounded-xl transition-all shadow-lg shadow-indigo-600/20 cursor-pointer"
            >
              <Plus className="w-4 h-4" />
              <span>Add Activity</span>
            </button>
          </div>
        </div>

        {/* Date Navigation Bar */}
        <div className="bg-slate-900 border border-slate-800 rounded-2xl p-4 flex flex-col sm:flex-row items-center justify-between gap-4">
          <div className="flex items-center space-x-2">
            <button
              onClick={() => changeDateBy(-1)}
              className="p-2 rounded-xl bg-slate-800 hover:bg-slate-700 text-gray-300 transition-colors cursor-pointer"
              title="Previous Day"
            >
              <ChevronLeft className="w-4 h-4" />
            </button>
            <button
              onClick={setToday}
              className={`text-xs font-bold px-3 py-2 rounded-xl border transition-colors cursor-pointer ${
                isToday
                  ? 'bg-indigo-600 text-white border-indigo-500'
                  : 'bg-slate-800 text-gray-300 border-slate-700 hover:text-white'
              }`}
            >
              Today
            </button>
            <button
              onClick={() => changeDateBy(1)}
              className="p-2 rounded-xl bg-slate-800 hover:bg-slate-700 text-gray-300 transition-colors cursor-pointer"
              title="Next Day"
            >
              <ChevronRight className="w-4 h-4" />
            </button>
            <span className="text-sm font-bold text-white pl-2">{dateFormatted}</span>
          </div>

          <div className="flex items-center space-x-3">
            <div className="relative">
              <input
                type="date"
                value={selectedDate}
                onChange={(e) => setSelectedDate(e.target.value)}
                className="bg-slate-950 border border-slate-800 rounded-xl px-3 py-2 text-xs text-white focus:outline-none focus:border-indigo-500"
              />
            </div>
          </div>
        </div>

        {(error || actionError) && (
          <div className="bg-rose-950/60 border border-rose-800/60 rounded-xl p-4 flex items-center space-x-3 text-xs text-rose-300">
            <AlertCircle className="w-4 h-4 shrink-0" />
            <span>{error || actionError}</span>
          </div>
        )}

        {/* Planned vs Actual Summary Banner */}
        {summary && (
          <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
            <div className="bg-slate-900 border border-slate-800 rounded-xl p-5 space-y-2">
              <div className="flex items-center justify-between text-xs text-gray-400">
                <span>Planned Study Time</span>
                <Clock className="w-4 h-4 text-indigo-400" />
              </div>
              <div className="text-2xl font-extrabold text-white">
                {formatMinutes(summary.plannedStudyDurationMinutes)}
              </div>
              <p className="text-[11px] text-gray-500">
                {summary.totalStudyBlocks} study block{summary.totalStudyBlocks !== 1 ? 's' : ''} scheduled
              </p>
            </div>

            <div className="bg-slate-900 border border-slate-800 rounded-xl p-5 space-y-2">
              <div className="flex items-center justify-between text-xs text-gray-400">
                <span>Actual Study Time</span>
                <Sparkles className="w-4 h-4 text-emerald-400" />
              </div>
              <div className="text-2xl font-extrabold text-emerald-400">
                {formatMinutes(summary.actualStudyDurationMinutes)}
              </div>
              <p className="text-[11px] text-gray-500">
                {summary.completedStudyBlocks} of {summary.totalStudyBlocks} blocks completed
              </p>
            </div>

            <div className="bg-slate-900 border border-slate-800 rounded-xl p-5 space-y-2">
              <div className="flex items-center justify-between text-xs text-gray-400">
                <span>Schedule Adherence</span>
                <TrendingUp className="w-4 h-4 text-indigo-400" />
              </div>
              <div className="flex items-baseline space-x-2">
                <span
                  className={`text-2xl font-extrabold ${
                    summary.adherencePercentage >= 80
                      ? 'text-emerald-400'
                      : summary.adherencePercentage >= 50
                      ? 'text-amber-400'
                      : 'text-gray-400'
                  }`}
                >
                  {summary.adherencePercentage}%
                </span>
              </div>
              <div className="h-1.5 bg-slate-800 rounded-full overflow-hidden">
                <div
                  className={`h-full rounded-full transition-all duration-500 ${
                    summary.adherencePercentage >= 80
                      ? 'bg-emerald-500'
                      : summary.adherencePercentage >= 50
                      ? 'bg-amber-500'
                      : 'bg-indigo-500'
                  }`}
                  style={{ width: `${Math.min(100, summary.adherencePercentage)}%` }}
                />
              </div>
            </div>

            <div className="bg-slate-900 border border-slate-800 rounded-xl p-5 space-y-2">
              <div className="flex items-center justify-between text-xs text-gray-400">
                <span>Block Status</span>
                <CheckCircle2 className="w-4 h-4 text-gray-400" />
              </div>
              <div className="text-2xl font-extrabold text-white">
                {summary.completedStudyBlocks} <span className="text-sm font-normal text-gray-500">/ {summary.totalBlocks} total</span>
              </div>
              <p className="text-[11px] text-gray-500">
                {summary.skippedStudyBlocks} skipped activity block{summary.skippedStudyBlocks !== 1 ? 's' : ''}
              </p>
            </div>
          </div>
        )}

        {/* Daily Timeline */}
        {isLoading ? (
          <div className="min-h-[300px] flex items-center justify-center text-gray-400">
            <Loader2 className="w-5 h-5 animate-spin text-indigo-500 mr-2" />
            <span className="text-sm">Loading daily schedule...</span>
          </div>
        ) : schedules.length === 0 ? (
          <div className="bg-slate-900/60 border border-slate-800/80 rounded-2xl p-16 text-center space-y-4">
            <Calendar className="w-12 h-12 text-gray-600 mx-auto" />
            <h3 className="text-base font-bold text-white">No Scheduled Activities</h3>
            <p className="text-xs text-gray-400 max-w-sm mx-auto">
              No entries found for {dateFormatted}. Add activities or create a weekly timetable entry to automatically generate routines.
            </p>
            <button
              onClick={openCreateModal}
              className="inline-flex items-center space-x-2 bg-indigo-600 hover:bg-indigo-500 text-white font-bold text-xs px-5 py-2.5 rounded-xl transition-all cursor-pointer"
            >
              <Plus className="w-4 h-4" />
              <span>Add First Activity</span>
            </button>
          </div>
        ) : (
          <div className="space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-base font-bold text-white tracking-tight">Timeline</h3>
              <span className="text-xs text-gray-500">
                {schedules.length} activit{schedules.length !== 1 ? 'ies' : 'y'}
              </span>
            </div>

            <div className="space-y-3">
              {schedules.map((item) => {
                const actCfg = ACTIVITY_CONFIG[item.activityType] || ACTIVITY_CONFIG.OTHER;
                const statusCfg = STATUS_CONFIG[item.status] || STATUS_CONFIG.PLANNED;
                const StatusIcon = statusCfg.icon;
                const isStudy = item.activityType === 'STUDY' || item.activityType === 'CLASS' || item.activityType === 'ASSIGNMENT';
                const isActionable = item.status === 'PLANNED' || item.status === 'IN_PROGRESS';

                return (
                  <div
                    key={item.id}
                    className={`bg-slate-900 border rounded-2xl p-5 transition-all flex flex-col md:flex-row md:items-center justify-between gap-4 ${
                      item.status === 'COMPLETED'
                        ? 'border-emerald-950 bg-slate-900/80'
                        : item.status === 'IN_PROGRESS'
                        ? 'border-indigo-600/80 shadow-md shadow-indigo-600/10'
                        : item.status === 'SKIPPED' || item.status === 'CANCELLED'
                        ? 'border-slate-800 opacity-60'
                        : 'border-slate-800 hover:border-slate-700'
                    }`}
                  >
                    {/* Left: Time & Main Info */}
                    <div className="flex items-start space-x-4 min-w-0 flex-1">
                      {/* Time pill */}
                      <div className="text-center shrink-0 w-24 bg-slate-950/80 border border-slate-800 rounded-xl p-2.5 space-y-0.5">
                        <div className="text-xs font-mono font-bold text-white">
                          {formatTimeRange(item.startTime, item.endTime)}
                        </div>
                        <div className="text-[10px] text-gray-500 font-semibold">
                          {item.plannedDurationMinutes} min
                        </div>
                      </div>

                      {/* Content */}
                      <div className="space-y-2 min-w-0 flex-1">
                        <div className="flex flex-wrap items-center gap-2">
                          <span className={`text-[10px] font-bold px-2 py-0.5 rounded-full border ${actCfg.style}`}>
                            {actCfg.label}
                          </span>
                          <span className={`inline-flex items-center space-x-1 text-[10px] font-bold px-2 py-0.5 rounded-full border ${statusCfg.style}`}>
                            <StatusIcon className="w-3 h-3" />
                            <span>{statusCfg.label}</span>
                          </span>
                          {item.sourceTimetableEntryId && (
                            <span className="text-[9px] font-semibold text-gray-500 bg-slate-800/80 border border-slate-700 px-1.5 py-0.5 rounded">
                              Recurring
                            </span>
                          )}
                        </div>

                        <h4 className="text-base font-bold text-white break-words">{item.title}</h4>

                        {/* Subject & Goal */}
                        <div className="flex flex-wrap items-center gap-3 text-xs text-gray-400">
                          {item.subject && (
                            <div className="flex items-center space-x-1.5">
                              <span
                                className="w-2.5 h-2.5 rounded-full"
                                style={{ backgroundColor: item.subject.colorCode || '#4F46E5' }}
                              />
                              <span className="font-semibold text-gray-300">{item.subject.name}</span>
                            </div>
                          )}
                          {item.goalTitle && (
                            <div className="flex items-center space-x-1 text-indigo-400">
                              <Target className="w-3 h-3" />
                              <span className="truncate max-w-[200px]">{item.goalTitle}</span>
                            </div>
                          )}
                        </div>

                        {item.notes && (
                          <p className="text-xs text-gray-400 italic bg-slate-950/40 p-2 rounded-lg border border-slate-800/60">
                            &quot;{item.notes}&quot;
                          </p>
                        )}
                      </div>
                    </div>

                    {/* Right: Actions */}
                    <div className="flex flex-wrap items-center gap-2 shrink-0 md:border-l md:border-slate-800 md:pl-4">
                      {item.status === 'PLANNED' && (
                        <button
                          onClick={() => handleAction(item.id, 'start')}
                          className="flex items-center space-x-1 text-xs font-bold bg-indigo-600 hover:bg-indigo-500 text-white px-3 py-2 rounded-xl transition-all cursor-pointer"
                        >
                          <Play className="w-3.5 h-3.5 fill-current" />
                          <span>Start</span>
                        </button>
                      )}

                      {isActionable && (
                        <button
                          onClick={() => handleAction(item.id, 'complete')}
                          className="flex items-center space-x-1 text-xs font-bold bg-emerald-600 hover:bg-emerald-500 text-white px-3 py-2 rounded-xl transition-all cursor-pointer"
                        >
                          <Check className="w-3.5 h-3.5" />
                          <span>Complete</span>
                        </button>
                      )}

                      {isActionable && (
                        <button
                          onClick={() => handleAction(item.id, 'skip')}
                          className="flex items-center space-x-1 text-xs font-semibold bg-slate-800 hover:bg-slate-700 text-gray-300 px-3 py-2 rounded-xl border border-slate-700 transition-all cursor-pointer"
                          title="Skip Activity"
                        >
                          <SkipForward className="w-3.5 h-3.5" />
                          <span className="hidden sm:inline">Skip</span>
                        </button>
                      )}

                      {isStudy && isToday && (
                        <Link
                          href={`/focus`}
                          className="flex items-center space-x-1 text-xs font-semibold text-indigo-400 hover:text-indigo-300 bg-indigo-950/50 hover:bg-indigo-950 border border-indigo-800 px-3 py-2 rounded-xl transition-all"
                        >
                          <Sparkles className="w-3.5 h-3.5" />
                          <span>Focus</span>
                        </Link>
                      )}

                      <button
                        onClick={() => openEditModal(item)}
                        className="p-2 rounded-xl bg-slate-800 hover:bg-slate-700 text-gray-400 hover:text-white border border-slate-700 transition-colors cursor-pointer"
                        title="Edit Activity"
                      >
                        <Edit3 className="w-3.5 h-3.5" />
                      </button>

                      <button
                        onClick={() => handleAction(item.id, 'delete')}
                        className="p-2 rounded-xl bg-slate-800 hover:bg-rose-950 text-gray-400 hover:text-rose-400 border border-slate-700 hover:border-rose-800 transition-colors cursor-pointer"
                        title="Delete Activity"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          </div>
        )}
      </div>

      {/* Add / Edit Activity Modal */}
      {showModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 backdrop-blur-sm">
          <div className="bg-slate-900 border border-slate-700 rounded-2xl w-full max-w-lg shadow-2xl">
            <div className="flex items-center justify-between px-6 pt-6 pb-4 border-b border-slate-800">
              <div className="flex items-center space-x-3">
                <div className="w-8 h-8 rounded-lg bg-indigo-950 border border-indigo-800 flex items-center justify-center">
                  <Calendar className="w-4 h-4 text-indigo-400" />
                </div>
                <div>
                  <h3 className="text-sm font-bold text-white">
                    {editingId ? 'Edit Activity' : 'Add Scheduled Activity'}
                  </h3>
                  <p className="text-[11px] text-gray-400">{dateFormatted}</p>
                </div>
              </div>
              <button
                onClick={() => setShowModal(false)}
                className="p-1.5 rounded-lg hover:bg-slate-800 text-gray-400 hover:text-white transition-colors cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleSaveActivity} className="p-6 space-y-4">
              {actionError && (
                <div className="bg-rose-950/60 border border-rose-800 rounded-lg p-3 text-xs text-rose-300 flex items-center space-x-2">
                  <AlertCircle className="w-3.5 h-3.5 shrink-0" />
                  <span>{actionError}</span>
                </div>
              )}

              {/* Title */}
              <div className="space-y-1.5">
                <label className="text-xs font-medium text-gray-300">
                  Title <span className="text-rose-400">*</span>
                </label>
                <input
                  type="text"
                  value={form.title}
                  onChange={(e) => setForm((f) => ({ ...f, title: e.target.value }))}
                  placeholder="e.g. Operating Systems Lecture, DSA Practice"
                  className={`w-full bg-slate-950/80 border rounded-xl px-4 py-3 text-sm text-white focus:outline-none focus:border-indigo-500 transition-colors ${
                    formErrors.title ? 'border-rose-700' : 'border-slate-800'
                  }`}
                />
                {formErrors.title && <p className="text-[11px] text-rose-400">{formErrors.title}</p>}
              </div>

              {/* Activity Type & Subject */}
              <div className="grid grid-cols-2 gap-3">
                <div className="space-y-1.5">
                  <label className="text-xs font-medium text-gray-300">Activity Type</label>
                  <select
                    value={form.activityType}
                    onChange={(e) => setForm((f) => ({ ...f, activityType: e.target.value as ActivityType }))}
                    className="w-full bg-slate-950/80 border border-slate-800 rounded-xl px-3 py-3 text-sm text-white focus:outline-none focus:border-indigo-500"
                  >
                    <option value="STUDY">Study</option>
                    <option value="CLASS">Class</option>
                    <option value="ASSIGNMENT">Assignment</option>
                    <option value="BREAK">Break</option>
                    <option value="MEAL">Meal</option>
                    <option value="EXERCISE">Exercise</option>
                    <option value="SLEEP">Sleep</option>
                    <option value="PERSONAL">Personal</option>
                    <option value="OTHER">Other</option>
                  </select>
                </div>

                <div className="space-y-1.5">
                  <label className="text-xs font-medium text-gray-300">
                    Subject <span className="text-gray-600">(optional)</span>
                  </label>
                  <select
                    value={form.subjectId}
                    onChange={(e) => setForm((f) => ({ ...f, subjectId: e.target.value }))}
                    className="w-full bg-slate-950/80 border border-slate-800 rounded-xl px-3 py-3 text-sm text-white focus:outline-none focus:border-indigo-500"
                  >
                    <option value="">None</option>
                    {subjects.map((s) => (
                      <option key={s.id} value={s.id}>
                        {s.name}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              {/* Start & End Times */}
              <div className="grid grid-cols-2 gap-3">
                <div className="space-y-1.5">
                  <label className="text-xs font-medium text-gray-300">
                    Start Time <span className="text-rose-400">*</span>
                  </label>
                  <input
                    type="time"
                    value={form.startTime}
                    onChange={(e) => setForm((f) => ({ ...f, startTime: e.target.value }))}
                    className="w-full bg-slate-950/80 border border-slate-800 rounded-xl px-3 py-3 text-sm text-white focus:outline-none focus:border-indigo-500"
                  />
                  {formErrors.startTime && <p className="text-[11px] text-rose-400">{formErrors.startTime}</p>}
                </div>

                <div className="space-y-1.5">
                  <label className="text-xs font-medium text-gray-300">
                    End Time <span className="text-rose-400">*</span>
                  </label>
                  <input
                    type="time"
                    value={form.endTime}
                    onChange={(e) => setForm((f) => ({ ...f, endTime: e.target.value }))}
                    className="w-full bg-slate-950/80 border border-slate-800 rounded-xl px-3 py-3 text-sm text-white focus:outline-none focus:border-indigo-500"
                  />
                  {formErrors.endTime && <p className="text-[11px] text-rose-400">{formErrors.endTime}</p>}
                </div>
              </div>

              {/* Goal Link */}
              <div className="space-y-1.5">
                <label className="text-xs font-medium text-gray-300">
                  Link to Goal <span className="text-gray-600">(optional)</span>
                </label>
                <select
                  value={form.goalId}
                  onChange={(e) => setForm((f) => ({ ...f, goalId: e.target.value }))}
                  className="w-full bg-slate-950/80 border border-slate-800 rounded-xl px-3 py-3 text-sm text-white focus:outline-none focus:border-indigo-500"
                >
                  <option value="">None</option>
                  {goals.map((g) => (
                    <option key={g.id} value={g.id}>
                      [{g.goalType}] {g.title}
                    </option>
                  ))}
                </select>
              </div>

              {/* Notes */}
              <div className="space-y-1.5">
                <label className="text-xs font-medium text-gray-300">
                  Notes <span className="text-gray-600">(optional)</span>
                </label>
                <textarea
                  value={form.notes}
                  onChange={(e) => setForm((f) => ({ ...f, notes: e.target.value }))}
                  placeholder="e.g. Chapter 4 exercises, bring textbook"
                  rows={2}
                  className="w-full bg-slate-950/80 border border-slate-800 rounded-xl px-4 py-3 text-sm text-white focus:outline-none focus:border-indigo-500 resize-none"
                />
              </div>

              {/* Actions */}
              <div className="flex items-center justify-end space-x-3 pt-2">
                <button
                  type="button"
                  onClick={() => setShowModal(false)}
                  className="text-xs font-semibold text-gray-400 hover:text-white px-4 py-2.5 rounded-xl transition-colors cursor-pointer"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={isSubmitting}
                  className="bg-indigo-600 hover:bg-indigo-500 disabled:opacity-50 text-white font-bold text-xs px-6 py-2.5 rounded-xl transition-all flex items-center space-x-2 cursor-pointer shadow-lg shadow-indigo-600/20"
                >
                  {isSubmitting ? (
                    <Loader2 className="w-4 h-4 animate-spin" />
                  ) : (
                    <Save className="w-4 h-4" />
                  )}
                  <span>{isSubmitting ? 'Saving...' : editingId ? 'Update Activity' : 'Add Activity'}</span>
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </AppLayout>
  );
}

export default function DailySchedulePage() {
  return (
    <Suspense
      fallback={
        <AppLayout>
          <div className="min-h-[400px] flex items-center justify-center text-gray-400">
            <Loader2 className="w-5 h-5 animate-spin text-indigo-500 mr-2" />
            <span className="text-sm">Loading schedule...</span>
          </div>
        </AppLayout>
      }
    >
      <DailyScheduleContent />
    </Suspense>
  );
}

