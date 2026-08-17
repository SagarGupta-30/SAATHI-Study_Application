'use client';

import React, { useState, useEffect, useCallback } from 'react';
import { useParams, useRouter } from 'next/navigation';
import Link from 'next/link';
import { AppLayout } from '@/components/layout/AppLayout';
import {
  GoalResponse, GoalPriority, GoalStatus,
  getGoalById, updateGoal, updateGoalProgress,
  startGoal, completeGoal, cancelGoal, deleteGoal,
  getSubjects, SubjectDto
} from '@/lib/api/client';
import {
  Target, ArrowLeft, Loader2, AlertCircle, CheckCircle2,
  XCircle, Play, Trash2, Calendar, BookMarked, Clock, Edit3,
  Save, X
} from 'lucide-react';

const PRIORITY_CONFIG: Record<GoalPriority, { label: string; style: string }> = {
  HIGH: { label: 'HIGH', style: 'bg-rose-950 text-rose-300 border-rose-800' },
  MEDIUM: { label: 'MEDIUM', style: 'bg-amber-950 text-amber-300 border-amber-800' },
  LOW: { label: 'LOW', style: 'bg-slate-800 text-gray-400 border-slate-700' },
  URGENT: { label: 'URGENT', style: 'bg-purple-950 text-purple-300 border-purple-800' },
};

const STATUS_CONFIG: Record<GoalStatus, { label: string; icon: React.ElementType; barColor: string }> = {
  TODO: { label: 'To Do', icon: Clock, barColor: 'bg-gray-500' },
  IN_PROGRESS: { label: 'In Progress', icon: Play, barColor: 'bg-indigo-500' },
  COMPLETED: { label: 'Completed', icon: CheckCircle2, barColor: 'bg-emerald-500' },
  CANCELLED: { label: 'Cancelled', icon: XCircle, barColor: 'bg-rose-500' },
};

export default function GoalDetailPage() {
  const params = useParams();
  const router = useRouter();
  const goalId = params.id as string;

  const [goal, setGoal] = useState<GoalResponse | null>(null);
  const [subjects, setSubjects] = useState<SubjectDto[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);
  const [isActionLoading, setIsActionLoading] = useState(false);

  // Progress slider
  const [progressValue, setProgressValue] = useState(0);
  const [isSavingProgress, setIsSavingProgress] = useState(false);

  // Edit mode
  const [isEditing, setIsEditing] = useState(false);
  const [editTitle, setEditTitle] = useState('');
  const [editDescription, setEditDescription] = useState('');
  const [editPriority, setEditPriority] = useState<GoalPriority>('MEDIUM');
  const [editSubjectId, setEditSubjectId] = useState('');
  const [editTargetDate, setEditTargetDate] = useState('');
  const [isSavingEdit, setIsSavingEdit] = useState(false);

  const fetchGoal = useCallback(async () => {
    setIsLoading(true);
    setError(null);
    try {
      const res = await getGoalById(goalId);
      setGoal(res.data);
      setProgressValue(res.data.progress);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to load goal');
    } finally {
      setIsLoading(false);
    }
  }, [goalId]);

  useEffect(() => {
    fetchGoal();
    getSubjects().then(r => setSubjects(r.data || [])).catch(() => {});
  }, [fetchGoal]);

  const startEditing = () => {
    if (!goal) return;
    setEditTitle(goal.title);
    setEditDescription(goal.description || '');
    setEditPriority(goal.priority);
    setEditSubjectId(goal.subject?.id || '');
    setEditTargetDate(goal.targetDate ? new Date(goal.targetDate).toISOString().split('T')[0] : '');
    setIsEditing(true);
  };

  const saveEdit = async () => {
    if (!editTitle.trim()) return;
    setIsSavingEdit(true);
    setActionError(null);
    try {
      await updateGoal(goalId, {
        title: editTitle.trim(),
        description: editDescription.trim() || undefined,
        priority: editPriority,
        subjectId: editSubjectId || undefined,
        clearSubject: !editSubjectId,
        targetDate: editTargetDate ? new Date(editTargetDate).toISOString() : undefined,
        clearTargetDate: !editTargetDate,
      });
      setIsEditing(false);
      fetchGoal();
    } catch (err: unknown) {
      setActionError(err instanceof Error ? err.message : 'Failed to save changes');
    } finally {
      setIsSavingEdit(false);
    }
  };

  const handleSaveProgress = async () => {
    setIsSavingProgress(true);
    setActionError(null);
    try {
      const res = await updateGoalProgress(goalId, progressValue);
      setGoal(res.data);
      setProgressValue(res.data.progress);
    } catch (err: unknown) {
      setActionError(err instanceof Error ? err.message : 'Failed to update progress');
    } finally {
      setIsSavingProgress(false);
    }
  };

  const handleAction = async (action: 'start' | 'complete' | 'cancel' | 'delete') => {
    if (action === 'delete' && !window.confirm('Permanently delete this goal?')) return;
    setIsActionLoading(true);
    setActionError(null);
    try {
      if (action === 'start') { const r = await startGoal(goalId); setGoal(r.data); }
      else if (action === 'complete') { const r = await completeGoal(goalId); setGoal(r.data); setProgressValue(100); }
      else if (action === 'cancel') { const r = await cancelGoal(goalId); setGoal(r.data); }
      else { await deleteGoal(goalId); router.push('/goals'); }
    } catch (err: unknown) {
      setActionError(err instanceof Error ? err.message : `Action failed`);
    } finally {
      setIsActionLoading(false);
    }
  };

  if (isLoading) {
    return (
      <AppLayout>
        <div className="min-h-[400px] flex items-center justify-center text-gray-400">
          <Loader2 className="w-5 h-5 animate-spin text-indigo-500 mr-2" />
          <span className="text-sm">Loading goal...</span>
        </div>
      </AppLayout>
    );
  }

  if (error || !goal) {
    return (
      <AppLayout>
        <div className="max-w-xl mx-auto space-y-4 pt-8">
          <div className="bg-rose-950/60 border border-rose-800 rounded-xl p-5 text-rose-300 text-sm">
            {error || 'Goal not found'}
          </div>
          <Link href="/goals" className="inline-flex items-center space-x-2 text-xs text-indigo-400 hover:text-indigo-300">
            <ArrowLeft className="w-3.5 h-3.5" />
            <span>Back to Goals</span>
          </Link>
        </div>
      </AppLayout>
    );
  }

  const statusCfg = STATUS_CONFIG[goal.status];
  const StatusIcon = statusCfg.icon;
  const priorityCfg = PRIORITY_CONFIG[goal.priority];
  const isActionable = goal.status === 'TODO' || goal.status === 'IN_PROGRESS';

  return (
    <AppLayout>
      <div className="max-w-3xl mx-auto space-y-6">
        {/* Back link */}
        <Link href="/goals" className="inline-flex items-center space-x-2 text-xs font-semibold text-indigo-400 hover:text-indigo-300">
          <ArrowLeft className="w-3.5 h-3.5" />
          <span>Back to Goals</span>
        </Link>

        {(error || actionError) && (
          <div className="bg-rose-950/60 border border-rose-800 rounded-xl p-4 flex items-center space-x-3 text-xs text-rose-300">
            <AlertCircle className="w-4 h-4 shrink-0" />
            <span>{error || actionError}</span>
          </div>
        )}

        {/* Main Goal Card */}
        <div className="bg-slate-900 border border-slate-800 rounded-2xl overflow-hidden shadow-xl">
          {/* Header */}
          <div className="p-6 border-b border-slate-800 space-y-4">
            <div className="flex items-start justify-between gap-4">
              <div className="flex items-center space-x-3 flex-1 min-w-0">
                <div className="w-10 h-10 rounded-xl bg-indigo-950 border border-indigo-800/60 flex items-center justify-center shrink-0">
                  <Target className="w-5 h-5 text-indigo-400" />
                </div>
                <div className="min-w-0">
                  {isEditing ? (
                    <input
                      autoFocus
                      value={editTitle}
                      onChange={e => setEditTitle(e.target.value)}
                      className="w-full text-lg font-bold text-white bg-slate-800 border border-slate-700 rounded-lg px-3 py-1.5 focus:outline-none focus:border-indigo-500"
                    />
                  ) : (
                    <h2 className="text-xl font-bold text-white break-words">{goal.title}</h2>
                  )}
                </div>
              </div>

              {/* Edit / Save / Cancel buttons */}
              <div className="flex items-center gap-2 shrink-0">
                {isEditing ? (
                  <>
                    <button
                      onClick={saveEdit}
                      disabled={isSavingEdit}
                      className="flex items-center space-x-1.5 bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-bold px-3 py-1.5 rounded-lg cursor-pointer"
                    >
                      {isSavingEdit ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <Save className="w-3.5 h-3.5" />}
                      <span>Save</span>
                    </button>
                    <button
                      onClick={() => setIsEditing(false)}
                      className="p-1.5 rounded-lg hover:bg-slate-800 text-gray-400 cursor-pointer"
                    >
                      <X className="w-4 h-4" />
                    </button>
                  </>
                ) : isActionable && (
                  <button
                    onClick={startEditing}
                    className="flex items-center space-x-1.5 bg-slate-800 hover:bg-slate-700 text-gray-300 text-xs font-semibold px-3 py-1.5 rounded-lg border border-slate-700 cursor-pointer"
                  >
                    <Edit3 className="w-3.5 h-3.5" />
                    <span>Edit</span>
                  </button>
                )}
              </div>
            </div>

            {/* Metadata badges */}
            <div className="flex flex-wrap gap-2">
              <span className={`text-[10px] font-bold px-2.5 py-1 rounded-full border ${priorityCfg.style}`}>
                {priorityCfg.label}
              </span>
              <span className="text-[10px] font-bold px-2.5 py-1 rounded-full border bg-indigo-950 text-indigo-300 border-indigo-800">
                {goal.goalType}
              </span>
              <span className={`inline-flex items-center space-x-1 text-[10px] font-bold px-2.5 py-1 rounded-full border ${
                goal.status === 'COMPLETED' ? 'bg-emerald-950 text-emerald-300 border-emerald-800'
                  : goal.status === 'CANCELLED' ? 'bg-rose-950 text-rose-300 border-rose-800'
                  : goal.status === 'IN_PROGRESS' ? 'bg-indigo-950 text-indigo-300 border-indigo-800'
                  : 'bg-slate-800 text-gray-400 border-slate-700'
              }`}>
                <StatusIcon className="w-3 h-3" />
                <span>{statusCfg.label}</span>
              </span>
            </div>
          </div>

          {/* Body */}
          <div className="p-6 space-y-6">
            {/* Description */}
            <div className="space-y-2">
              <label className="text-xs font-semibold text-gray-500 uppercase tracking-wider">Description</label>
              {isEditing ? (
                <textarea
                  value={editDescription}
                  onChange={e => setEditDescription(e.target.value)}
                  rows={3}
                  placeholder="Optional description..."
                  className="w-full bg-slate-800 border border-slate-700 rounded-xl px-4 py-3 text-sm text-white focus:outline-none focus:border-indigo-500 resize-none"
                />
              ) : (
                <p className="text-sm text-gray-300 leading-relaxed">
                  {goal.description || <span className="text-gray-600 italic">No description provided.</span>}
                </p>
              )}
            </div>

            {/* Edit metadata row */}
            {isEditing && (
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
                <div className="space-y-1.5">
                  <label className="text-xs font-medium text-gray-400">Priority</label>
                  <select
                    value={editPriority}
                    onChange={e => setEditPriority(e.target.value as GoalPriority)}
                    className="w-full bg-slate-800 border border-slate-700 rounded-xl px-3 py-2.5 text-sm text-white focus:outline-none"
                  >
                    <option value="HIGH">High</option>
                    <option value="MEDIUM">Medium</option>
                    <option value="LOW">Low</option>
                  </select>
                </div>
                <div className="space-y-1.5">
                  <label className="text-xs font-medium text-gray-400">Subject</label>
                  <select
                    value={editSubjectId}
                    onChange={e => setEditSubjectId(e.target.value)}
                    className="w-full bg-slate-800 border border-slate-700 rounded-xl px-3 py-2.5 text-sm text-white focus:outline-none"
                  >
                    <option value="">None</option>
                    {subjects.map(s => <option key={s.id} value={s.id}>{s.name}</option>)}
                  </select>
                </div>
                <div className="space-y-1.5">
                  <label className="text-xs font-medium text-gray-400">Target Date</label>
                  <input
                    type="date"
                    value={editTargetDate}
                    onChange={e => setEditTargetDate(e.target.value)}
                    className="w-full bg-slate-800 border border-slate-700 rounded-xl px-3 py-2.5 text-sm text-white focus:outline-none"
                  />
                </div>
              </div>
            )}

            {/* Meta info grid */}
            {!isEditing && (
              <div className="grid grid-cols-2 sm:grid-cols-3 gap-4 bg-slate-950/60 border border-slate-800 rounded-xl p-4">
                {goal.subject && (
                  <div className="space-y-1">
                    <p className="text-[10px] font-semibold text-gray-500 uppercase tracking-wider">Subject</p>
                    <div className="flex items-center space-x-1.5">
                      <span className="w-2.5 h-2.5 rounded-full" style={{ backgroundColor: goal.subject.colorCode || '#4F46E5' }} />
                      <span className="text-xs font-semibold text-white">{goal.subject.name}</span>
                    </div>
                  </div>
                )}
                {goal.targetDate && (
                  <div className="space-y-1">
                    <p className="text-[10px] font-semibold text-gray-500 uppercase tracking-wider">Target Date</p>
                    <div className="flex items-center space-x-1.5 text-xs font-semibold text-white">
                      <Calendar className="w-3 h-3 text-indigo-400" />
                      <span>{new Date(goal.targetDate).toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' })}</span>
                    </div>
                  </div>
                )}
                <div className="space-y-1">
                  <p className="text-[10px] font-semibold text-gray-500 uppercase tracking-wider">Created</p>
                  <p className="text-xs font-semibold text-white">
                    {new Date(goal.createdAt).toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' })}
                  </p>
                </div>
                {goal.completedAt && (
                  <div className="space-y-1">
                    <p className="text-[10px] font-semibold text-gray-500 uppercase tracking-wider">Completed</p>
                    <p className="text-xs font-semibold text-emerald-400">
                      {new Date(goal.completedAt).toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' })}
                    </p>
                  </div>
                )}
              </div>
            )}

            {/* Progress Slider */}
            {isActionable && (
              <div className="space-y-3 bg-slate-950/60 border border-slate-800 rounded-xl p-5">
                <div className="flex items-center justify-between">
                  <h4 className="text-sm font-bold text-white">Update Progress</h4>
                  <span className={`text-lg font-mono font-extrabold ${progressValue >= 100 ? 'text-emerald-400' : 'text-indigo-400'}`}>
                    {progressValue}%
                  </span>
                </div>

                {/* Progress bar */}
                <div className="h-2 bg-slate-800 rounded-full overflow-hidden">
                  <div
                    className={`h-full rounded-full transition-all duration-300 ${progressValue >= 100 ? 'bg-emerald-500' : 'bg-indigo-500'}`}
                    style={{ width: `${progressValue}%` }}
                  />
                </div>

                <input
                  type="range"
                  min="0"
                  max="100"
                  step="5"
                  value={progressValue}
                  onChange={e => setProgressValue(Number(e.target.value))}
                  className="w-full accent-indigo-500"
                />

                {/* Quick presets */}
                <div className="flex flex-wrap gap-2">
                  {[0, 25, 50, 75, 100].map(p => (
                    <button
                      key={p}
                      type="button"
                      onClick={() => setProgressValue(p)}
                      className={`text-[11px] font-bold px-3 py-1 rounded-lg border transition-all cursor-pointer ${
                        progressValue === p
                          ? 'bg-indigo-600 text-white border-indigo-500'
                          : 'bg-slate-800 text-gray-400 border-slate-700 hover:text-white'
                      }`}
                    >
                      {p}%
                    </button>
                  ))}
                </div>

                <button
                  onClick={handleSaveProgress}
                  disabled={isSavingProgress || progressValue === goal.progress}
                  className="w-full bg-indigo-600 hover:bg-indigo-500 disabled:opacity-50 text-white font-bold text-xs py-2.5 rounded-xl transition-all flex items-center justify-center space-x-2 cursor-pointer"
                >
                  {isSavingProgress ? <Loader2 className="w-4 h-4 animate-spin" /> : <Save className="w-4 h-4" />}
                  <span>{isSavingProgress ? 'Saving...' : 'Save Progress'}</span>
                </button>
              </div>
            )}

            {/* Current progress display (non-actionable) */}
            {!isActionable && (
              <div className="space-y-2">
                <div className="flex items-center justify-between text-xs">
                  <span className="text-gray-500 font-medium">Final Progress</span>
                  <span className={`font-bold ${goal.progress >= 100 ? 'text-emerald-400' : 'text-gray-400'}`}>{goal.progress}%</span>
                </div>
                <div className="h-2 bg-slate-800 rounded-full overflow-hidden">
                  <div
                    className={`h-full rounded-full ${goal.progress >= 100 ? 'bg-emerald-500' : 'bg-gray-600'}`}
                    style={{ width: `${goal.progress}%` }}
                  />
                </div>
              </div>
            )}
          </div>

          {/* Action Footer */}
          {(true) && (
            <div className="px-6 py-4 border-t border-slate-800 flex items-center justify-between gap-4">
              <div className="flex items-center gap-3">
                {goal.status === 'TODO' && (
                  <button
                    onClick={() => handleAction('start')}
                    disabled={isActionLoading}
                    className="flex items-center space-x-2 bg-indigo-600 hover:bg-indigo-500 text-white font-bold text-xs px-4 py-2 rounded-xl transition-all cursor-pointer"
                  >
                    {isActionLoading ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <Play className="w-3.5 h-3.5" />}
                    <span>Start Goal</span>
                  </button>
                )}
                {isActionable && (
                  <button
                    onClick={() => handleAction('complete')}
                    disabled={isActionLoading}
                    className="flex items-center space-x-2 bg-emerald-600 hover:bg-emerald-500 text-white font-bold text-xs px-4 py-2 rounded-xl transition-all cursor-pointer"
                  >
                    {isActionLoading ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <CheckCircle2 className="w-3.5 h-3.5" />}
                    <span>Mark Complete</span>
                  </button>
                )}
                {isActionable && (
                  <button
                    onClick={() => handleAction('cancel')}
                    disabled={isActionLoading}
                    className="flex items-center space-x-2 bg-slate-800 hover:bg-rose-950/60 border border-slate-700 hover:border-rose-800 text-gray-300 hover:text-rose-300 font-semibold text-xs px-4 py-2 rounded-xl transition-all cursor-pointer"
                  >
                    <XCircle className="w-3.5 h-3.5" />
                    <span>Cancel</span>
                  </button>
                )}
              </div>

              <button
                onClick={() => handleAction('delete')}
                disabled={isActionLoading}
                className="flex items-center space-x-1.5 text-gray-500 hover:text-rose-400 text-xs font-semibold transition-colors cursor-pointer"
              >
                <Trash2 className="w-3.5 h-3.5" />
                <span>Delete</span>
              </button>
            </div>
          )}
        </div>
      </div>
    </AppLayout>
  );
}
