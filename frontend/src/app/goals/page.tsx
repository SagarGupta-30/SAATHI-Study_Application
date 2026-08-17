'use client';

import React, { useState, useEffect, useCallback } from 'react';
import Link from 'next/link';
import { AppLayout } from '@/components/layout/AppLayout';
import {
  GoalResponse, GoalStatus, GoalType, GoalPriority,
  CreateGoalRequest, SubjectDto,
  listGoals, createGoal, startGoal, completeGoal, cancelGoal, deleteGoal,
  getSubjects,
  PageResponse
} from '@/lib/api/client';
import {
  Target, Plus, Loader2, AlertCircle, CheckCircle2, XCircle,
  Clock, ChevronRight, ChevronLeft, Filter, Calendar, BookMarked,
  Sparkles, Play, X
} from 'lucide-react';

const PRIORITY_CONFIG: Record<GoalPriority, { label: string; style: string }> = {
  HIGH: { label: 'HIGH', style: 'bg-rose-950 text-rose-300 border-rose-800' },
  MEDIUM: { label: 'MED', style: 'bg-amber-950 text-amber-300 border-amber-800' },
  LOW: { label: 'LOW', style: 'bg-slate-800 text-gray-400 border-slate-700' },
  URGENT: { label: 'URGENT', style: 'bg-purple-950 text-purple-300 border-purple-800' },
};

const STATUS_CONFIG: Record<GoalStatus, { label: string; icon: React.ElementType; style: string }> = {
  TODO: { label: 'Todo', icon: Clock, style: 'text-gray-400 bg-slate-800 border-slate-700' },
  IN_PROGRESS: { label: 'In Progress', icon: Play, style: 'text-indigo-300 bg-indigo-950 border-indigo-800' },
  COMPLETED: { label: 'Completed', icon: CheckCircle2, style: 'text-emerald-300 bg-emerald-950 border-emerald-800' },
  CANCELLED: { label: 'Cancelled', icon: XCircle, style: 'text-rose-300 bg-rose-950 border-rose-800' },
};

export default function GoalsPage() {
  const [goals, setGoals] = useState<GoalResponse[]>([]);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [currentPage, setCurrentPage] = useState(0);
  const [filterStatus, setFilterStatus] = useState<GoalStatus | ''>('');
  const [subjects, setSubjects] = useState<SubjectDto[]>([]);

  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);

  // Modal
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [form, setForm] = useState<CreateGoalRequest>({
    title: '',
    description: '',
    goalType: 'PERSONAL',
    priority: 'MEDIUM',
  });
  const [formErrors, setFormErrors] = useState<Record<string, string>>({});
  const [isCreating, setIsCreating] = useState(false);

  const fetchGoals = useCallback(async () => {
    setIsLoading(true);
    setError(null);
    try {
      const res = await listGoals({
        page: currentPage,
        size: 12,
        status: filterStatus || undefined,
      });
      const pageData = res.data as unknown as PageResponse<GoalResponse>;
      setGoals(pageData.content);
      setTotalPages(pageData.totalPages);
      setTotalElements(pageData.totalElements);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to load goals');
    } finally {
      setIsLoading(false);
    }
  }, [currentPage, filterStatus]);

  useEffect(() => {
    fetchGoals();
  }, [fetchGoals]);

  useEffect(() => {
    getSubjects().then(r => setSubjects(r.data || [])).catch(() => {});
  }, []);

  const validateForm = (): boolean => {
    const errs: Record<string, string> = {};
    if (!form.title.trim()) errs.title = 'Title is required';
    else if (form.title.trim().length > 200) errs.title = 'Title must be under 200 characters';
    if (form.description && form.description.length > 1000) errs.description = 'Description must be under 1000 characters';
    setFormErrors(errs);
    return Object.keys(errs).length === 0;
  };

  const handleCreateGoal = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!validateForm()) return;
    setIsCreating(true);
    setActionError(null);
    try {
      await createGoal({
        ...form,
        title: form.title.trim(),
        description: form.description?.trim() || undefined,
        subjectId: form.subjectId || undefined,
        targetDate: form.targetDate || undefined,
      });
      setShowCreateModal(false);
      setForm({ title: '', description: '', goalType: 'PERSONAL', priority: 'MEDIUM' });
      setCurrentPage(0);
      fetchGoals();
    } catch (err: unknown) {
      setActionError(err instanceof Error ? err.message : 'Failed to create goal');
    } finally {
      setIsCreating(false);
    }
  };

  const handleAction = async (id: string, action: 'start' | 'complete' | 'cancel' | 'delete') => {
    if (action === 'delete' && !window.confirm('Delete this goal?')) return;
    setActionError(null);
    try {
      if (action === 'start') await startGoal(id);
      else if (action === 'complete') await completeGoal(id);
      else if (action === 'cancel') await cancelGoal(id);
      else await deleteGoal(id);
      fetchGoals();
    } catch (err: unknown) {
      setActionError(err instanceof Error ? err.message : `Failed to ${action} goal`);
    }
  };

  const formatTargetDate = (date?: string) => {
    if (!date) return null;
    const d = new Date(date);
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    const isToday = d.toDateString() === today.toDateString();
    const isPast = d < today;
    return {
      text: isToday ? 'Due today' : d.toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' }),
      isPast,
      isToday,
    };
  };

  const filterTabs: { label: string; value: GoalStatus | '' }[] = [
    { label: 'All', value: '' },
    { label: 'Active', value: 'IN_PROGRESS' },
    { label: 'Todo', value: 'TODO' },
    { label: 'Completed', value: 'COMPLETED' },
    { label: 'Cancelled', value: 'CANCELLED' },
  ];

  return (
    <AppLayout>
      <div className="space-y-8 max-w-6xl mx-auto">
        {/* Header */}
        <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
          <div className="space-y-1">
            <h2 className="text-2xl font-bold text-white tracking-tight">Goals</h2>
            <p className="text-xs text-gray-400">Know what you want to accomplish.</p>
          </div>
          <button
            onClick={() => setShowCreateModal(true)}
            className="inline-flex items-center space-x-2 bg-indigo-600 hover:bg-indigo-500 text-white font-bold text-xs px-5 py-3 rounded-xl transition-all shadow-lg shadow-indigo-600/20 cursor-pointer w-fit"
          >
            <Plus className="w-4 h-4" />
            <span>New Goal</span>
          </button>
        </div>

        {/* Filter Tabs */}
        <div className="flex flex-wrap items-center gap-2 border-b border-slate-800 pb-4">
          {filterTabs.map(tab => (
            <button
              key={tab.value}
              onClick={() => { setFilterStatus(tab.value); setCurrentPage(0); }}
              className={`text-xs font-semibold px-4 py-2 rounded-lg border transition-all cursor-pointer ${
                filterStatus === tab.value
                  ? 'bg-indigo-600 text-white border-indigo-500'
                  : 'bg-slate-900 text-gray-400 border-slate-800 hover:text-white'
              }`}
            >
              {tab.label}
            </button>
          ))}
          <span className="ml-auto text-xs text-gray-500">
            {totalElements} goal{totalElements !== 1 ? 's' : ''}
          </span>
        </div>

        {(error || actionError) && (
          <div className="bg-rose-950/60 border border-rose-800/60 rounded-xl p-4 flex items-center space-x-3 text-xs text-rose-300">
            <AlertCircle className="w-4 h-4 shrink-0" />
            <span>{error || actionError}</span>
          </div>
        )}

        {/* Goals Grid */}
        {isLoading ? (
          <div className="min-h-[300px] flex items-center justify-center text-gray-400">
            <Loader2 className="w-5 h-5 animate-spin text-indigo-500 mr-2" />
            <span className="text-sm">Loading goals...</span>
          </div>
        ) : goals.length === 0 ? (
          <div className="bg-slate-900/60 border border-slate-800/80 rounded-2xl p-16 text-center space-y-4">
            <Target className="w-12 h-12 text-gray-600 mx-auto" />
            <h3 className="text-base font-bold text-white">No Goals Found</h3>
            <p className="text-xs text-gray-400 max-w-sm mx-auto">
              {filterStatus ? `No ${filterStatus.toLowerCase().replace('_', ' ')} goals. Try a different filter.` : 'Create your first goal to get started.'}
            </p>
            <button
              onClick={() => setShowCreateModal(true)}
              className="inline-flex items-center space-x-2 bg-indigo-600 hover:bg-indigo-500 text-white font-bold text-xs px-5 py-2.5 rounded-xl transition-all cursor-pointer"
            >
              <Plus className="w-4 h-4" />
              <span>Create First Goal</span>
            </button>
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-5">
            {goals.map(goal => {
              const dateInfo = formatTargetDate(goal.targetDate);
              const priority = PRIORITY_CONFIG[goal.priority];
              const statusCfg = STATUS_CONFIG[goal.status];
              const StatusIcon = statusCfg.icon;

              return (
                <div key={goal.id} className="bg-slate-900 border border-slate-800 rounded-2xl p-5 flex flex-col justify-between hover:border-slate-700 transition-all group">
                  <div className="space-y-3">
                    {/* Top row: priority badge + status badge */}
                    <div className="flex items-center justify-between">
                      <span className={`text-[10px] font-bold px-2 py-0.5 rounded-full border ${priority.style}`}>
                        {priority.label}
                      </span>
                      <span className={`inline-flex items-center space-x-1 text-[10px] font-bold px-2 py-0.5 rounded-full border ${statusCfg.style}`}>
                        <StatusIcon className="w-3 h-3" />
                        <span>{statusCfg.label}</span>
                      </span>
                    </div>

                    {/* Title */}
                    <Link href={`/goals/${goal.id}`} className="block group/link">
                      <h3 className="text-sm font-bold text-white group-hover/link:text-indigo-300 transition-colors leading-snug">
                        {goal.title}
                      </h3>
                    </Link>

                    {/* Subject */}
                    {goal.subject && (
                      <div className="flex items-center space-x-1.5 text-xs text-gray-400">
                        <span className="w-2 h-2 rounded-full" style={{ backgroundColor: goal.subject.colorCode || '#4F46E5' }} />
                        <span>{goal.subject.name}</span>
                      </div>
                    )}

                    {/* Goal Type */}
                    <span className="inline-block text-[10px] font-semibold text-indigo-400 bg-indigo-950/50 border border-indigo-900/60 px-2 py-0.5 rounded-full">
                      {goal.goalType}
                    </span>

                    {/* Progress Bar */}
                    <div className="space-y-1.5">
                      <div className="flex items-center justify-between text-[11px]">
                        <span className="text-gray-500 font-medium">Progress</span>
                        <span className={`font-bold ${goal.progress >= 100 ? 'text-emerald-400' : goal.progress > 0 ? 'text-indigo-400' : 'text-gray-500'}`}>
                          {goal.progress}%
                        </span>
                      </div>
                      <div className="h-1.5 bg-slate-800 rounded-full overflow-hidden">
                        <div
                          className={`h-full rounded-full transition-all duration-500 ${
                            goal.progress >= 100 ? 'bg-emerald-500' : 'bg-indigo-500'
                          }`}
                          style={{ width: `${goal.progress}%` }}
                        />
                      </div>
                    </div>

                    {/* Target date */}
                    {dateInfo && (
                      <div className={`flex items-center space-x-1.5 text-[11px] font-semibold ${dateInfo.isPast ? 'text-rose-400' : dateInfo.isToday ? 'text-amber-400' : 'text-gray-500'}`}>
                        <Calendar className="w-3 h-3" />
                        <span>{dateInfo.text}</span>
                        {dateInfo.isPast && !dateInfo.isToday && goal.status !== 'COMPLETED' && (
                          <span className="text-[9px] bg-rose-950 text-rose-400 border border-rose-800 px-1.5 py-0.5 rounded-full font-bold">OVERDUE</span>
                        )}
                      </div>
                    )}
                  </div>

                  {/* Action buttons */}
                  <div className="flex items-center gap-2 mt-5 pt-4 border-t border-slate-800/80">
                    {goal.status === 'TODO' && (
                      <button
                        onClick={() => handleAction(goal.id, 'start')}
                        className="text-[11px] font-bold text-indigo-400 hover:text-indigo-300 flex items-center space-x-1 cursor-pointer"
                      >
                        <Play className="w-3 h-3" />
                        <span>Start</span>
                      </button>
                    )}
                    {(goal.status === 'TODO' || goal.status === 'IN_PROGRESS') && (
                      <button
                        onClick={() => handleAction(goal.id, 'complete')}
                        className="text-[11px] font-bold text-emerald-400 hover:text-emerald-300 flex items-center space-x-1 cursor-pointer"
                      >
                        <CheckCircle2 className="w-3 h-3" />
                        <span>Complete</span>
                      </button>
                    )}
                    {(goal.status === 'TODO' || goal.status === 'IN_PROGRESS') && (
                      <button
                        onClick={() => handleAction(goal.id, 'cancel')}
                        className="text-[11px] font-semibold text-gray-500 hover:text-rose-400 flex items-center space-x-1 cursor-pointer"
                      >
                        <XCircle className="w-3 h-3" />
                        <span>Cancel</span>
                      </button>
                    )}
                    <Link
                      href={`/goals/${goal.id}`}
                      className="ml-auto text-[11px] font-semibold text-gray-500 hover:text-white flex items-center space-x-1 group/link"
                    >
                      <span>Details</span>
                      <ChevronRight className="w-3 h-3 group-hover/link:translate-x-0.5 transition-transform" />
                    </Link>
                  </div>
                </div>
              );
            })}
          </div>
        )}

        {/* Pagination */}
        {totalPages > 1 && (
          <div className="flex items-center justify-between pt-4">
            <span className="text-xs text-gray-400">Page {currentPage + 1} of {totalPages}</span>
            <div className="flex items-center space-x-2">
              <button
                disabled={currentPage === 0}
                onClick={() => setCurrentPage(p => Math.max(0, p - 1))}
                className="p-2 rounded-lg bg-slate-900 border border-slate-800 hover:bg-slate-800 disabled:opacity-50 text-gray-300 cursor-pointer"
              >
                <ChevronLeft className="w-4 h-4" />
              </button>
              <button
                disabled={currentPage >= totalPages - 1}
                onClick={() => setCurrentPage(p => p + 1)}
                className="p-2 rounded-lg bg-slate-900 border border-slate-800 hover:bg-slate-800 disabled:opacity-50 text-gray-300 cursor-pointer"
              >
                <ChevronRight className="w-4 h-4" />
              </button>
            </div>
          </div>
        )}
      </div>

      {/* Create Goal Modal */}
      {showCreateModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 backdrop-blur-sm">
          <div className="bg-slate-900 border border-slate-700 rounded-2xl w-full max-w-lg shadow-2xl">
            <div className="flex items-center justify-between px-6 pt-6 pb-4 border-b border-slate-800">
              <div className="flex items-center space-x-3">
                <div className="w-8 h-8 rounded-lg bg-indigo-950 border border-indigo-800 flex items-center justify-center">
                  <Target className="w-4 h-4 text-indigo-400" />
                </div>
                <div>
                  <h3 className="text-sm font-bold text-white">New Goal</h3>
                  <p className="text-[11px] text-gray-400">Define what you want to accomplish</p>
                </div>
              </div>
              <button
                onClick={() => setShowCreateModal(false)}
                className="p-1.5 rounded-lg hover:bg-slate-800 text-gray-400 hover:text-white transition-colors cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleCreateGoal} className="p-6 space-y-4">
              {actionError && (
                <div className="bg-rose-950/60 border border-rose-800 rounded-lg p-3 text-xs text-rose-300 flex items-center space-x-2">
                  <AlertCircle className="w-3.5 h-3.5 shrink-0" />
                  <span>{actionError}</span>
                </div>
              )}

              {/* Title */}
              <div className="space-y-1.5">
                <label className="text-xs font-medium text-gray-300">Title <span className="text-rose-400">*</span></label>
                <input
                  type="text"
                  value={form.title}
                  onChange={e => setForm(f => ({ ...f, title: e.target.value }))}
                  placeholder="e.g. Complete Linked List chapter"
                  className={`w-full bg-slate-950/80 border rounded-xl px-4 py-3 text-sm text-white focus:outline-none focus:border-indigo-500 transition-colors ${formErrors.title ? 'border-rose-700' : 'border-slate-800'}`}
                />
                {formErrors.title && <p className="text-[11px] text-rose-400">{formErrors.title}</p>}
              </div>

              {/* Description */}
              <div className="space-y-1.5">
                <label className="text-xs font-medium text-gray-300">Description <span className="text-gray-600">(optional)</span></label>
                <textarea
                  value={form.description || ''}
                  onChange={e => setForm(f => ({ ...f, description: e.target.value }))}
                  placeholder="Brief description of this goal..."
                  rows={2}
                  className="w-full bg-slate-950/80 border border-slate-800 rounded-xl px-4 py-3 text-sm text-white focus:outline-none focus:border-indigo-500 transition-colors resize-none"
                />
              </div>

              {/* Row: Type + Priority */}
              <div className="grid grid-cols-2 gap-3">
                <div className="space-y-1.5">
                  <label className="text-xs font-medium text-gray-300">Goal Type</label>
                  <select
                    value={form.goalType}
                    onChange={e => setForm(f => ({ ...f, goalType: e.target.value as GoalType }))}
                    className="w-full bg-slate-950/80 border border-slate-800 rounded-xl px-3 py-3 text-sm text-white focus:outline-none focus:border-indigo-500"
                  >
                    <option value="PERSONAL">Personal</option>
                    <option value="DAILY">Daily</option>
                    <option value="WEEKLY">Weekly</option>
                  </select>
                </div>
                <div className="space-y-1.5">
                  <label className="text-xs font-medium text-gray-300">Priority</label>
                  <select
                    value={form.priority}
                    onChange={e => setForm(f => ({ ...f, priority: e.target.value as GoalPriority }))}
                    className="w-full bg-slate-950/80 border border-slate-800 rounded-xl px-3 py-3 text-sm text-white focus:outline-none focus:border-indigo-500"
                  >
                    <option value="HIGH">High</option>
                    <option value="MEDIUM">Medium</option>
                    <option value="LOW">Low</option>
                  </select>
                </div>
              </div>

              {/* Row: Subject + Target Date */}
              <div className="grid grid-cols-2 gap-3">
                <div className="space-y-1.5">
                  <label className="text-xs font-medium text-gray-300">Subject <span className="text-gray-600">(optional)</span></label>
                  <select
                    value={form.subjectId || ''}
                    onChange={e => setForm(f => ({ ...f, subjectId: e.target.value || undefined }))}
                    className="w-full bg-slate-950/80 border border-slate-800 rounded-xl px-3 py-3 text-sm text-white focus:outline-none focus:border-indigo-500"
                  >
                    <option value="">None</option>
                    {subjects.map(sub => (
                      <option key={sub.id} value={sub.id}>{sub.name}</option>
                    ))}
                  </select>
                </div>
                <div className="space-y-1.5">
                  <label className="text-xs font-medium text-gray-300">Target Date <span className="text-gray-600">(optional)</span></label>
                  <input
                    type="date"
                    value={form.targetDate ? new Date(form.targetDate).toISOString().split('T')[0] : ''}
                    onChange={e => setForm(f => ({ ...f, targetDate: e.target.value ? new Date(e.target.value).toISOString() : undefined }))}
                    className="w-full bg-slate-950/80 border border-slate-800 rounded-xl px-3 py-3 text-sm text-white focus:outline-none focus:border-indigo-500"
                  />
                </div>
              </div>

              {/* Actions */}
              <div className="flex items-center justify-end space-x-3 pt-2">
                <button
                  type="button"
                  onClick={() => setShowCreateModal(false)}
                  className="text-xs font-semibold text-gray-400 hover:text-white px-4 py-2.5 rounded-xl transition-colors cursor-pointer"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={isCreating}
                  className="bg-indigo-600 hover:bg-indigo-500 disabled:opacity-50 text-white font-bold text-xs px-6 py-2.5 rounded-xl transition-all flex items-center space-x-2 cursor-pointer"
                >
                  {isCreating ? <Loader2 className="w-4 h-4 animate-spin" /> : <Sparkles className="w-4 h-4" />}
                  <span>{isCreating ? 'Creating...' : 'Create Goal'}</span>
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </AppLayout>
  );
}
