'use client';

import React, { useState, useEffect, useCallback } from 'react';
import Link from 'next/link';
import { AppLayout } from '@/components/layout/AppLayout';
import {
  getStudySessionHistory,
  getSubjects,
  StudySessionResponse,
  SubjectDto,
  SessionStatus
} from '@/lib/api/client';
import {
  History,
  ArrowLeft,
  ChevronLeft,
  ChevronRight,
  Filter,
  Loader2,
  Clock,
  CheckCircle2,
  XCircle,
  Pause,
  AlertCircle
} from 'lucide-react';

export default function SessionHistoryPage() {
  const [historyPage, setHistoryPage] = useState<StudySessionResponse[]>([]);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [currentPage, setCurrentPage] = useState(0);

  const [subjects, setSubjects] = useState<SubjectDto[]>([]);
  const [selectedSubjectId, setSelectedSubjectId] = useState<string>('');
  const [selectedStatus, setSelectedStatus] = useState<string>('');

  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const fetchHistory = useCallback(async () => {
    setIsLoading(true);
    setError(null);
    try {
      const res = await getStudySessionHistory({
        page: currentPage,
        size: 10,
        subjectId: selectedSubjectId || undefined,
        status: (selectedStatus as SessionStatus) || undefined,
      });

      setHistoryPage(res.data.content);
      setTotalPages(res.data.totalPages);
      setTotalElements(res.data.totalElements);
    } catch (err: unknown) {
      if (err instanceof Error) {
        setError(err.message);
      } else {
        setError('Failed to fetch session history');
      }
    } finally {
      setIsLoading(false);
    }
  }, [currentPage, selectedSubjectId, selectedStatus]);

  useEffect(() => {
    getSubjects().then((res) => setSubjects(res.data || [])).catch(() => {});
  }, []);

  useEffect(() => {
    fetchHistory();
  }, [fetchHistory]);

  const formatDuration = (seconds: number) => {
    const mins = Math.floor(seconds / 60);
    const secs = seconds % 60;
    if (mins >= 60) {
      const hrs = Math.floor(mins / 60);
      const remMins = mins % 60;
      return `${hrs}h ${remMins}m`;
    }
    return secs > 0 ? `${mins}m ${secs}s` : `${mins}m`;
  };

  const statusBadges: Record<SessionStatus, { label: string; style: string; icon: React.ElementType }> = {
    PLANNED: { label: 'Planned', style: 'bg-slate-800 text-gray-300 border-slate-700', icon: Clock },
    RUNNING: { label: 'Running', style: 'bg-emerald-950 text-emerald-300 border-emerald-800', icon: Clock },
    PAUSED: { label: 'Paused', style: 'bg-amber-950 text-amber-300 border-amber-800', icon: Pause },
    COMPLETED: { label: 'Completed', style: 'bg-emerald-950 text-emerald-300 border-emerald-800', icon: CheckCircle2 },
    CANCELLED: { label: 'Cancelled', style: 'bg-rose-950 text-rose-300 border-rose-800', icon: XCircle },
  };

  return (
    <AppLayout>
      <div className="space-y-6 max-w-5xl mx-auto">
        {/* Top Breadcrumb & Header */}
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div className="space-y-1">
            <Link href="/focus" className="inline-flex items-center space-x-2 text-xs font-semibold text-indigo-400 hover:text-indigo-300 mb-1">
              <ArrowLeft className="w-3.5 h-3.5" />
              <span>Back to Focus Timer</span>
            </Link>
            <h2 className="text-2xl font-bold text-white tracking-tight flex items-center space-x-3">
              <History className="w-6 h-6 text-indigo-400" />
              <span>Study Session History</span>
            </h2>
          </div>

          <span className="text-xs text-gray-400 bg-slate-900 border border-slate-800 px-3.5 py-1.5 rounded-full w-fit">
            Total Sessions: <strong className="text-white font-bold">{totalElements}</strong>
          </span>
        </div>

        {/* Filter Bar */}
        <div className="bg-slate-900 border border-slate-800 rounded-xl p-4 flex flex-col sm:flex-row items-center justify-between gap-4">
          <div className="flex items-center space-x-2 text-xs text-gray-400">
            <Filter className="w-4 h-4 text-indigo-400" />
            <span className="font-semibold text-white">Filter By:</span>
          </div>

          <div className="flex flex-wrap items-center gap-3 w-full sm:w-auto">
            {/* Subject Filter */}
            <select
              value={selectedSubjectId}
              onChange={(e) => { setSelectedSubjectId(e.target.value); setCurrentPage(0); }}
              className="bg-slate-950 border border-slate-800 rounded-lg px-3 py-2 text-xs text-white focus:outline-none focus:border-indigo-500"
            >
              <option value="">All Subjects</option>
              {subjects.map((sub) => (
                <option key={sub.id} value={sub.id}>
                  {sub.name}
                </option>
              ))}
            </select>

            {/* Status Filter */}
            <select
              value={selectedStatus}
              onChange={(e) => { setSelectedStatus(e.target.value); setCurrentPage(0); }}
              className="bg-slate-950 border border-slate-800 rounded-lg px-3 py-2 text-xs text-white focus:outline-none focus:border-indigo-500"
            >
              <option value="">All Statuses</option>
              <option value="COMPLETED">Completed</option>
              <option value="CANCELLED">Cancelled</option>
              <option value="RUNNING">Running</option>
              <option value="PAUSED">Paused</option>
            </select>
          </div>
        </div>

        {error && (
          <div className="bg-rose-950/60 border border-rose-800/60 rounded-xl p-4 flex items-center space-x-3 text-xs text-rose-300">
            <AlertCircle className="w-4 h-4 text-rose-400 shrink-0" />
            <span>{error}</span>
          </div>
        )}

        {/* History Content */}
        {isLoading ? (
          <div className="min-h-[300px] flex items-center justify-center text-gray-400 text-sm">
            <div className="flex items-center space-x-2">
              <Loader2 className="w-5 h-5 animate-spin text-indigo-500" />
              <span>Loading session history...</span>
            </div>
          </div>
        ) : historyPage.length === 0 ? (
          <div className="bg-slate-900/60 border border-slate-800/80 rounded-2xl p-12 text-center space-y-3">
            <Clock className="w-10 h-10 text-gray-500 mx-auto" />
            <h3 className="text-base font-bold text-white">No Sessions Found</h3>
            <p className="text-xs text-gray-400 max-w-sm mx-auto">
              No study sessions match your current filter settings. Complete focus sessions to build your history log.
            </p>
          </div>
        ) : (
          <div className="space-y-4">
            <div className="bg-slate-900 border border-slate-800 rounded-2xl overflow-hidden shadow-xl">
              <div className="overflow-x-auto">
                <table className="w-full text-left text-xs">
                  <thead className="bg-slate-950/80 text-gray-400 font-semibold border-b border-slate-800">
                    <tr>
                      <th className="py-3.5 px-4">Date & Time</th>
                      <th className="py-3.5 px-4">Subject</th>
                      <th className="py-3.5 px-4">Type</th>
                      <th className="py-3.5 px-4">Planned</th>
                      <th className="py-3.5 px-4">Actual Focus</th>
                      <th className="py-3.5 px-4">Status</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-800/80 text-gray-200">
                    {historyPage.map((sess) => {
                      const badge = statusBadges[sess.status] || statusBadges.PLANNED;
                      const Icon = badge.icon;

                      return (
                        <tr key={sess.id} className="hover:bg-slate-800/40 transition-colors">
                          <td className="py-3.5 px-4 font-mono text-[11px] text-gray-400">
                            {new Date(sess.createdAt).toLocaleString(undefined, {
                              year: 'numeric',
                              month: 'short',
                              day: 'numeric',
                              hour: '2-digit',
                              minute: '2-digit',
                            })}
                          </td>
                          <td className="py-3.5 px-4 font-semibold text-white">
                            <div className="flex items-center space-x-2">
                              <span
                                className="w-2.5 h-2.5 rounded-full"
                                style={{ backgroundColor: sess.subject?.colorCode || '#4F46E5' }}
                              />
                              <span>{sess.subject?.name || 'Unassigned'}</span>
                            </div>
                            {sess.objective && (
                              <p className="text-[11px] font-normal text-gray-400 italic mt-0.5 truncate max-w-xs">
                                &quot;{sess.objective}&quot;
                              </p>
                            )}
                          </td>
                          <td className="py-3.5 px-4 font-semibold text-indigo-400">
                            {sess.sessionType}
                          </td>
                          <td className="py-3.5 px-4 text-gray-400">
                            {formatDuration(sess.plannedDurationSeconds)}
                          </td>
                          <td className="py-3.5 px-4 font-bold text-emerald-400">
                            {formatDuration(sess.actualDurationSeconds)}
                          </td>
                          <td className="py-3.5 px-4">
                            <span className={`inline-flex items-center space-x-1 px-2.5 py-1 rounded-full text-[10px] font-bold border ${badge.style}`}>
                              <Icon className="w-3 h-3" />
                              <span>{badge.label}</span>
                            </span>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            </div>

            {/* Pagination Controls */}
            {totalPages > 1 && (
              <div className="flex items-center justify-between pt-2">
                <span className="text-xs text-gray-400">
                  Page {currentPage + 1} of {totalPages}
                </span>

                <div className="flex items-center space-x-2">
                  <button
                    disabled={currentPage === 0}
                    onClick={() => setCurrentPage((prev) => Math.max(0, prev - 1))}
                    className="p-2 rounded-lg bg-slate-900 border border-slate-800 hover:bg-slate-800 disabled:opacity-50 text-gray-300 transition-colors cursor-pointer"
                  >
                    <ChevronLeft className="w-4 h-4" />
                  </button>
                  <button
                    disabled={currentPage >= totalPages - 1}
                    onClick={() => setCurrentPage((prev) => prev + 1)}
                    className="p-2 rounded-lg bg-slate-900 border border-slate-800 hover:bg-slate-800 disabled:opacity-50 text-gray-300 transition-colors cursor-pointer"
                  >
                    <ChevronRight className="w-4 h-4" />
                  </button>
                </div>
              </div>
            )}
          </div>
        )}
      </div>
    </AppLayout>
  );
}
