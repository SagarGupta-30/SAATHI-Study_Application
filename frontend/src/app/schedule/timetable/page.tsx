'use client';

import React, { useState, useEffect, useCallback } from 'react';
import Link from 'next/link';
import { AppLayout } from '@/components/layout/AppLayout';
import {
  TimetableEntryResponse,
  TimetableEntryRequest,
  DayOfWeek,
  ActivityType,
  SubjectDto,
  getTimetable,
  createTimetableEntry,
  updateTimetableEntry,
  deleteTimetableEntry,
  toggleTimetableEntry,
  getSubjects
} from '@/lib/api/client';
import {
  Calendar,
  Clock,
  Plus,
  Trash2,
  Edit3,
  Loader2,
  AlertCircle,
  X,
  Save,
  CheckCircle2,
  ToggleLeft,
  ToggleRight,
  BookMarked
} from 'lucide-react';

const DAYS_OF_WEEK: { key: DayOfWeek; label: string; short: string }[] = [
  { key: 'MONDAY', label: 'Monday', short: 'Mon' },
  { key: 'TUESDAY', label: 'Tuesday', short: 'Tue' },
  { key: 'WEDNESDAY', label: 'Wednesday', short: 'Wed' },
  { key: 'THURSDAY', label: 'Thursday', short: 'Thu' },
  { key: 'FRIDAY', label: 'Friday', short: 'Fri' },
  { key: 'SATURDAY', label: 'Saturday', short: 'Sat' },
  { key: 'SUNDAY', label: 'Sunday', short: 'Sun' },
];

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

export default function TimetablePage() {
  const [entries, setEntries] = useState<TimetableEntryResponse[]>([]);
  const [subjects, setSubjects] = useState<SubjectDto[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);

  // Mobile selected tab
  const [selectedDayTab, setSelectedDayTab] = useState<DayOfWeek>('MONDAY');

  // Modal
  const [showModal, setShowModal] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [form, setForm] = useState<{
    dayOfWeek: DayOfWeek;
    title: string;
    activityType: ActivityType;
    startTime: string;
    endTime: string;
    subjectId: string;
    notes: string;
    isActive: boolean;
  }>({
    dayOfWeek: 'MONDAY',
    title: '',
    activityType: 'STUDY',
    startTime: '09:00',
    endTime: '10:00',
    subjectId: '',
    notes: '',
    isActive: true,
  });
  const [formErrors, setFormErrors] = useState<Record<string, string>>({});
  const [isSubmitting, setIsSubmitting] = useState(false);

  const fetchTimetableData = useCallback(async () => {
    setIsLoading(true);
    setError(null);
    try {
      const res = await getTimetable();
      setEntries(res.data || []);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to load timetable');
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchTimetableData();
    getSubjects().then((r) => setSubjects(r.data || [])).catch(() => {});
  }, [fetchTimetableData]);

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

  const openCreateModal = (day?: DayOfWeek) => {
    setEditingId(null);
    setForm({
      dayOfWeek: day || selectedDayTab || 'MONDAY',
      title: '',
      activityType: 'STUDY',
      startTime: '09:00',
      endTime: '10:00',
      subjectId: '',
      notes: '',
      isActive: true,
    });
    setFormErrors({});
    setActionError(null);
    setShowModal(true);
  };

  const openEditModal = (item: TimetableEntryResponse) => {
    setEditingId(item.id);
    setForm({
      dayOfWeek: item.dayOfWeek,
      title: item.title,
      activityType: item.activityType,
      startTime: item.startTime.substring(0, 5),
      endTime: item.endTime.substring(0, 5),
      subjectId: item.subject?.id || '',
      notes: item.notes || '',
      isActive: item.isActive,
    });
    setFormErrors({});
    setActionError(null);
    setShowModal(true);
  };

  const handleSaveEntry = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!validateForm()) return;
    setIsSubmitting(true);
    setActionError(null);
    try {
      const payload: TimetableEntryRequest = {
        dayOfWeek: form.dayOfWeek,
        title: form.title.trim(),
        activityType: form.activityType,
        startTime: form.startTime,
        endTime: form.endTime,
        subjectId: form.subjectId || undefined,
        notes: form.notes.trim() || undefined,
        isActive: form.isActive,
      };

      if (editingId) {
        await updateTimetableEntry(editingId, payload);
      } else {
        await createTimetableEntry(payload);
      }
      setShowModal(false);
      fetchTimetableData();
    } catch (err: unknown) {
      setActionError(err instanceof Error ? err.message : 'Failed to save timetable entry');
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleToggle = async (id: string) => {
    setActionError(null);
    try {
      await toggleTimetableEntry(id);
      fetchTimetableData();
    } catch (err: unknown) {
      setActionError(err instanceof Error ? err.message : 'Failed to toggle status');
    }
  };

  const handleDelete = async (id: string) => {
    if (!window.confirm('Delete this recurring timetable routine?')) return;
    setActionError(null);
    try {
      await deleteTimetableEntry(id);
      fetchTimetableData();
    } catch (err: unknown) {
      setActionError(err instanceof Error ? err.message : 'Failed to delete entry');
    }
  };

  const formatTimeRange = (start: string, end: string) => {
    const s = start.substring(0, 5);
    const e = end.substring(0, 5);
    return `${s} – ${e}`;
  };

  return (
    <AppLayout>
      <div className="space-y-8 max-w-7xl mx-auto">
        {/* Header & View Switcher */}
        <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
          <div className="space-y-1">
            <h2 className="text-2xl font-bold text-white tracking-tight">Weekly Timetable</h2>
            <p className="text-xs text-gray-400">
              Define your recurring routine. Active entries automatically generate your daily schedule each day.
            </p>
          </div>
          <div className="flex items-center space-x-3">
            <div className="flex bg-slate-900 border border-slate-800 rounded-xl p-1">
              <Link
                href="/schedule"
                className="text-xs font-semibold px-4 py-2 rounded-lg text-gray-400 hover:text-white transition-all"
              >
                Daily Schedule
              </Link>
              <Link
                href="/schedule/timetable"
                className="text-xs font-bold px-4 py-2 rounded-lg bg-indigo-600 text-white shadow-sm transition-all"
              >
                Weekly Timetable
              </Link>
            </div>
            <button
              onClick={() => openCreateModal()}
              className="inline-flex items-center space-x-2 bg-indigo-600 hover:bg-indigo-500 text-white font-bold text-xs px-4 py-3 rounded-xl transition-all shadow-lg shadow-indigo-600/20 cursor-pointer"
            >
              <Plus className="w-4 h-4" />
              <span>Add Routine</span>
            </button>
          </div>
        </div>

        {(error || actionError) && (
          <div className="bg-rose-950/60 border border-rose-800/60 rounded-xl p-4 flex items-center space-x-3 text-xs text-rose-300">
            <AlertCircle className="w-4 h-4 shrink-0" />
            <span>{error || actionError}</span>
          </div>
        )}

        {/* Mobile Day Tabs */}
        <div className="flex lg:hidden overflow-x-auto pb-2 gap-2 border-b border-slate-800">
          {DAYS_OF_WEEK.map((d) => (
            <button
              key={d.key}
              onClick={() => setSelectedDayTab(d.key)}
              className={`text-xs font-bold px-4 py-2.5 rounded-xl border whitespace-nowrap transition-all cursor-pointer ${
                selectedDayTab === d.key
                  ? 'bg-indigo-600 text-white border-indigo-500'
                  : 'bg-slate-900 text-gray-400 border-slate-800 hover:text-white'
              }`}
            >
              {d.label}
            </button>
          ))}
        </div>

        {/* Loading State */}
        {isLoading ? (
          <div className="min-h-[400px] flex items-center justify-center text-gray-400">
            <Loader2 className="w-5 h-5 animate-spin text-indigo-500 mr-2" />
            <span className="text-sm">Loading weekly timetable...</span>
          </div>
        ) : (
          <div>
            {/* Desktop 7-Column Grid */}
            <div className="hidden lg:grid lg:grid-cols-7 gap-3">
              {DAYS_OF_WEEK.map((day) => {
                const dayEntries = entries.filter((e) => e.dayOfWeek === day.key);
                return (
                  <div
                    key={day.key}
                    className="bg-slate-900/70 border border-slate-800 rounded-2xl p-3 flex flex-col space-y-3 min-h-[500px]"
                  >
                    {/* Day Column Header */}
                    <div className="flex items-center justify-between pb-2 border-b border-slate-800">
                      <div>
                        <h4 className="text-xs font-bold text-white uppercase tracking-wider">{day.short}</h4>
                        <span className="text-[10px] text-gray-500">
                          {dayEntries.length} routine{dayEntries.length !== 1 ? 's' : ''}
                        </span>
                      </div>
                      <button
                        onClick={() => openCreateModal(day.key)}
                        className="p-1 rounded-lg bg-slate-800 hover:bg-slate-700 text-gray-400 hover:text-white transition-colors cursor-pointer"
                        title={`Add ${day.label} Routine`}
                      >
                        <Plus className="w-3.5 h-3.5" />
                      </button>
                    </div>

                    {/* Cards */}
                    <div className="space-y-2.5 flex-1">
                      {dayEntries.length === 0 ? (
                        <div className="h-32 flex items-center justify-center text-center p-2 text-gray-600 text-[11px]">
                          No routines
                        </div>
                      ) : (
                        dayEntries.map((item) => {
                          const actCfg = ACTIVITY_CONFIG[item.activityType] || ACTIVITY_CONFIG.OTHER;
                          return (
                            <div
                              key={item.id}
                              className={`bg-slate-950 border rounded-xl p-3 space-y-2 transition-all group ${
                                item.isActive
                                  ? 'border-slate-800 hover:border-slate-700'
                                  : 'border-slate-900 opacity-50 bg-slate-950/40'
                              }`}
                            >
                              <div className="flex items-center justify-between">
                                <span className={`text-[9px] font-bold px-1.5 py-0.5 rounded-full border ${actCfg.style}`}>
                                  {actCfg.label}
                                </span>
                                <button
                                  onClick={() => handleToggle(item.id)}
                                  className="text-gray-400 hover:text-white transition-colors cursor-pointer"
                                  title={item.isActive ? 'Active (click to pause)' : 'Paused (click to activate)'}
                                >
                                  {item.isActive ? (
                                    <ToggleRight className="w-4 h-4 text-emerald-400" />
                                  ) : (
                                    <ToggleLeft className="w-4 h-4 text-gray-600" />
                                  )}
                                </button>
                              </div>

                              <div>
                                <h5 className="text-xs font-bold text-white leading-tight break-words">
                                  {item.title}
                                </h5>
                                <p className="text-[11px] font-mono text-gray-400 mt-1">
                                  {formatTimeRange(item.startTime, item.endTime)}
                                </p>
                              </div>

                              {item.subject && (
                                <div className="flex items-center space-x-1 text-[10px] text-gray-400">
                                  <span
                                    className="w-2 h-2 rounded-full shrink-0"
                                    style={{ backgroundColor: item.subject.colorCode || '#4F46E5' }}
                                  />
                                  <span className="truncate">{item.subject.name}</span>
                                </div>
                              )}

                              <div className="flex items-center justify-end space-x-1 pt-1 opacity-0 group-hover:opacity-100 transition-opacity">
                                <button
                                  onClick={() => openEditModal(item)}
                                  className="p-1 rounded bg-slate-800 hover:bg-slate-700 text-gray-400 hover:text-white cursor-pointer"
                                  title="Edit"
                                >
                                  <Edit3 className="w-3 h-3" />
                                </button>
                                <button
                                  onClick={() => handleDelete(item.id)}
                                  className="p-1 rounded bg-slate-800 hover:bg-rose-950 text-gray-400 hover:text-rose-400 cursor-pointer"
                                  title="Delete"
                                >
                                  <Trash2 className="w-3 h-3" />
                                </button>
                              </div>
                            </div>
                          );
                        })
                      )}
                    </div>
                  </div>
                );
              })}
            </div>

            {/* Mobile View */}
            <div className="lg:hidden space-y-3">
              {(() => {
                const dayEntries = entries.filter((e) => e.dayOfWeek === selectedDayTab);
                const dayLabel = DAYS_OF_WEEK.find((d) => d.key === selectedDayTab)?.label || 'Monday';

                return (
                  <div className="bg-slate-900 border border-slate-800 rounded-2xl p-4 space-y-4">
                    <div className="flex items-center justify-between pb-3 border-b border-slate-800">
                      <h4 className="text-sm font-bold text-white">{dayLabel} Routines</h4>
                      <button
                        onClick={() => openCreateModal(selectedDayTab)}
                        className="inline-flex items-center space-x-1 bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-bold px-3 py-1.5 rounded-lg cursor-pointer"
                      >
                        <Plus className="w-3.5 h-3.5" />
                        <span>Add Routine</span>
                      </button>
                    </div>

                    {dayEntries.length === 0 ? (
                      <div className="py-12 text-center text-gray-500 text-xs">
                        No routines scheduled for {dayLabel}.
                      </div>
                    ) : (
                      <div className="space-y-3">
                        {dayEntries.map((item) => {
                          const actCfg = ACTIVITY_CONFIG[item.activityType] || ACTIVITY_CONFIG.OTHER;
                          return (
                            <div
                              key={item.id}
                              className={`bg-slate-950 border rounded-xl p-4 flex items-center justify-between gap-4 ${
                                item.isActive ? 'border-slate-800' : 'border-slate-900 opacity-50'
                              }`}
                            >
                              <div className="space-y-1 min-w-0 flex-1">
                                <div className="flex items-center space-x-2">
                                  <span className={`text-[10px] font-bold px-2 py-0.5 rounded-full border ${actCfg.style}`}>
                                    {actCfg.label}
                                  </span>
                                  <span className="text-xs font-mono text-gray-400">
                                    {formatTimeRange(item.startTime, item.endTime)}
                                  </span>
                                </div>
                                <h5 className="text-sm font-bold text-white">{item.title}</h5>
                                {item.subject && (
                                  <div className="flex items-center space-x-1.5 text-xs text-gray-400">
                                    <span
                                      className="w-2 h-2 rounded-full"
                                      style={{ backgroundColor: item.subject.colorCode || '#4F46E5' }}
                                    />
                                    <span>{item.subject.name}</span>
                                  </div>
                                )}
                              </div>

                              <div className="flex items-center space-x-2 shrink-0">
                                <button
                                  onClick={() => handleToggle(item.id)}
                                  className="cursor-pointer"
                                  title={item.isActive ? 'Active' : 'Paused'}
                                >
                                  {item.isActive ? (
                                    <ToggleRight className="w-5 h-5 text-emerald-400" />
                                  ) : (
                                    <ToggleLeft className="w-5 h-5 text-gray-600" />
                                  )}
                                </button>
                                <button
                                  onClick={() => openEditModal(item)}
                                  className="p-1.5 rounded-lg bg-slate-800 text-gray-400 hover:text-white cursor-pointer"
                                >
                                  <Edit3 className="w-3.5 h-3.5" />
                                </button>
                                <button
                                  onClick={() => handleDelete(item.id)}
                                  className="p-1.5 rounded-lg bg-slate-800 text-gray-400 hover:text-rose-400 cursor-pointer"
                                >
                                  <Trash2 className="w-3.5 h-3.5" />
                                </button>
                              </div>
                            </div>
                          );
                        })}
                      </div>
                    )}
                  </div>
                );
              })()}
            </div>
          </div>
        )}
      </div>

      {/* Add / Edit Timetable Modal */}
      {showModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 backdrop-blur-sm">
          <div className="bg-slate-900 border border-slate-700 rounded-2xl w-full max-w-lg shadow-2xl">
            <div className="flex items-center justify-between px-6 pt-6 pb-4 border-b border-slate-800">
              <div className="flex items-center space-x-3">
                <div className="w-8 h-8 rounded-lg bg-indigo-950 border border-indigo-800 flex items-center justify-center">
                  <Clock className="w-4 h-4 text-indigo-400" />
                </div>
                <div>
                  <h3 className="text-sm font-bold text-white">
                    {editingId ? 'Edit Timetable Routine' : 'Add Weekly Routine'}
                  </h3>
                  <p className="text-[11px] text-gray-400">Recurring weekly schedule entry</p>
                </div>
              </div>
              <button
                onClick={() => setShowModal(false)}
                className="p-1.5 rounded-lg hover:bg-slate-800 text-gray-400 hover:text-white transition-colors cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleSaveEntry} className="p-6 space-y-4">
              {actionError && (
                <div className="bg-rose-950/60 border border-rose-800 rounded-lg p-3 text-xs text-rose-300 flex items-center space-x-2">
                  <AlertCircle className="w-3.5 h-3.5 shrink-0" />
                  <span>{actionError}</span>
                </div>
              )}

              {/* Day of Week */}
              <div className="space-y-1.5">
                <label className="text-xs font-medium text-gray-300">
                  Day of Week <span className="text-rose-400">*</span>
                </label>
                <select
                  value={form.dayOfWeek}
                  onChange={(e) => setForm((f) => ({ ...f, dayOfWeek: e.target.value as DayOfWeek }))}
                  className="w-full bg-slate-950/80 border border-slate-800 rounded-xl px-3 py-3 text-sm text-white focus:outline-none focus:border-indigo-500"
                >
                  {DAYS_OF_WEEK.map((d) => (
                    <option key={d.key} value={d.key}>
                      {d.label}
                    </option>
                  ))}
                </select>
              </div>

              {/* Title */}
              <div className="space-y-1.5">
                <label className="text-xs font-medium text-gray-300">
                  Title <span className="text-rose-400">*</span>
                </label>
                <input
                  type="text"
                  value={form.title}
                  onChange={(e) => setForm((f) => ({ ...f, title: e.target.value }))}
                  placeholder="e.g. Algorithms Lecture, Morning Gym, Java Study"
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

              {/* Notes */}
              <div className="space-y-1.5">
                <label className="text-xs font-medium text-gray-300">
                  Notes <span className="text-gray-600">(optional)</span>
                </label>
                <textarea
                  value={form.notes}
                  onChange={(e) => setForm((f) => ({ ...f, notes: e.target.value }))}
                  placeholder="e.g. Room 402, bring laptop"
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
                  <span>{isSubmitting ? 'Saving...' : editingId ? 'Update Routine' : 'Add Routine'}</span>
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </AppLayout>
  );
}
