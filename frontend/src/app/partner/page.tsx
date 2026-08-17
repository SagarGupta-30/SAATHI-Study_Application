'use client';

import React, { useState, useEffect, useCallback } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { AppLayout } from '@/components/layout/AppLayout';
import { useWebSocket } from '@/lib/websocket/WebSocketContext';
import {
  PartnerSummaryResponse,
  PartnerRequestResponse,
  UserSearchResponse,
  SubjectDto,
  getPartners,
  getIncomingPartnerRequests,
  getOutgoingPartnerRequests,
  searchUsers,
  sendPartnerRequest,
  acceptPartnerRequest,
  rejectPartnerRequest,
  cancelPartnerRequest,
  removePartner,
  getSubjects,
  sendStudyInvitation
} from '@/lib/api/client';
import {
  Users,
  Search,
  UserPlus,
  CheckCircle2,
  XCircle,
  Clock,
  ArrowRight,
  Loader2,
  AlertCircle,
  Building,
  UserCheck,
  Trash2,
  Check,
  X,
  Sparkles,
  Play,
  Lock
} from 'lucide-react';

export default function PartnerHubPage() {
  const router = useRouter();
  const { getPartnerPresence } = useWebSocket();

  const [activeTab, setActiveTab] = useState<'partners' | 'incoming' | 'outgoing' | 'search'>('partners');
  const [partners, setPartners] = useState<PartnerSummaryResponse[]>([]);
  const [incoming, setIncoming] = useState<PartnerRequestResponse[]>([]);
  const [outgoing, setOutgoing] = useState<PartnerRequestResponse[]>([]);
  const [subjects, setSubjects] = useState<SubjectDto[]>([]);

  // Search state
  const [searchQuery, setSearchQuery] = useState('');
  const [searchResults, setSearchResults] = useState<UserSearchResponse[]>([]);
  const [isSearching, setIsSearching] = useState(false);

  // Start Together Modal State
  const [inviteModalPartner, setInviteModalPartner] = useState<PartnerSummaryResponse | null>(null);
  const [selectedSubjectId, setSelectedSubjectId] = useState<string>('');
  const [durationMinutes, setDurationMinutes] = useState<number>(25);
  const [objective, setObjective] = useState<string>('');
  const [isInviting, setIsInviting] = useState<boolean>(false);

  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [actionSuccess, setActionSuccess] = useState<string | null>(null);

  const loadAllData = useCallback(async () => {
    setIsLoading(true);
    setError(null);
    try {
      const [pRes, inRes, outRes, sRes] = await Promise.all([
        getPartners(),
        getIncomingPartnerRequests(),
        getOutgoingPartnerRequests(),
        getSubjects(),
      ]);
      setPartners(pRes.data || []);
      setIncoming(inRes.data || []);
      setOutgoing(outRes.data || []);
      setSubjects(sRes.data || []);
      if (sRes.data && sRes.data.length > 0) {
        setSelectedSubjectId(sRes.data[0].id);
      }
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to load study partner data');
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    loadAllData();
  }, [loadAllData]);

  // Live search effect with debounce
  useEffect(() => {
    if (!searchQuery.trim()) {
      setSearchResults([]);
      return;
    }
    const timer = setTimeout(async () => {
      setIsSearching(true);
      try {
        const res = await searchUsers(searchQuery.trim());
        setSearchResults(res.data?.content || []);
      } catch {
        setSearchResults([]);
      } finally {
        setIsSearching(false);
      }
    }, 300);

    return () => clearTimeout(timer);
  }, [searchQuery]);

  const handleSendRequest = async (userId: string) => {
    setError(null);
    try {
      await sendPartnerRequest(userId);
      setActionSuccess('Study partner request sent!');
      loadAllData();
      if (searchQuery.trim()) {
        const res = await searchUsers(searchQuery.trim());
        setSearchResults(res.data?.content || []);
      }
      setTimeout(() => setActionSuccess(null), 3000);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to send partner request');
    }
  };

  const handleAccept = async (requestId: string) => {
    setError(null);
    try {
      await acceptPartnerRequest(requestId);
      setActionSuccess('Partner request accepted! You are now study partners.');
      loadAllData();
      setTimeout(() => setActionSuccess(null), 3000);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to accept partner request');
    }
  };

  const handleReject = async (requestId: string) => {
    setError(null);
    try {
      await rejectPartnerRequest(requestId);
      loadAllData();
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to decline request');
    }
  };

  const handleCancel = async (requestId: string) => {
    setError(null);
    try {
      await cancelPartnerRequest(requestId);
      loadAllData();
      if (searchQuery.trim()) {
        const res = await searchUsers(searchQuery.trim());
        setSearchResults(res.data?.content || []);
      }
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to cancel request');
    }
  };

  const handleRemove = async (partnerId: string, name: string) => {
    if (!window.confirm(`Disconnect from ${name}? You will no longer share accountability data.`)) return;
    setError(null);
    try {
      await removePartner(partnerId);
      setActionSuccess(`Disconnected from ${name}.`);
      loadAllData();
      setTimeout(() => setActionSuccess(null), 3000);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to remove partner');
    }
  };

  const handleStartTogether = async () => {
    if (!inviteModalPartner) return;
    setIsInviting(true);
    setError(null);
    try {
      const res = await sendStudyInvitation({
        partnerId: inviteModalPartner.userId,
        subjectId: selectedSubjectId || undefined,
        plannedDurationSeconds: durationMinutes * 60,
        objective: objective.trim() || undefined,
      });
      setInviteModalPartner(null);
      router.push(`/focus/shared/${res.data.id}`);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to send study invitation');
    } finally {
      setIsInviting(false);
    }
  };

  return (
    <AppLayout>
      <div className="space-y-8 max-w-6xl mx-auto">
        {/* Header Banner */}
        <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
          <div className="space-y-1">
            <h2 className="text-2xl font-bold text-white tracking-tight">Study Partner</h2>
            <p className="text-xs text-gray-400">Stay accountable. Study consistently with trusted peers.</p>
          </div>
          <button
            onClick={() => setActiveTab('search')}
            className="inline-flex items-center space-x-2 bg-indigo-600 hover:bg-indigo-500 text-white font-bold text-xs px-4 py-3 rounded-xl transition-all shadow-lg shadow-indigo-600/20 cursor-pointer w-fit"
          >
            <UserPlus className="w-4 h-4" />
            <span>Find a Study Partner</span>
          </button>
        </div>

        {/* Feedback alerts */}
        {error && (
          <div className="bg-rose-950/60 border border-rose-800/60 rounded-xl p-4 flex items-center space-x-3 text-xs text-rose-300">
            <AlertCircle className="w-4 h-4 shrink-0" />
            <span>{error}</span>
          </div>
        )}

        {actionSuccess && (
          <div className="bg-emerald-950/60 border border-emerald-800/60 rounded-xl p-4 flex items-center space-x-3 text-xs text-emerald-300">
            <CheckCircle2 className="w-4 h-4 shrink-0" />
            <span>{actionSuccess}</span>
          </div>
        )}

        {/* Navigation Tabs */}
        <div className="flex overflow-x-auto pb-1 gap-2 border-b border-slate-800">
          <button
            onClick={() => setActiveTab('partners')}
            className={`text-xs font-bold px-4 py-2.5 rounded-xl border whitespace-nowrap transition-all cursor-pointer flex items-center space-x-2 ${
              activeTab === 'partners'
                ? 'bg-indigo-600 text-white border-indigo-500'
                : 'bg-slate-900 text-gray-400 border-slate-800 hover:text-white'
            }`}
          >
            <Users className="w-3.5 h-3.5" />
            <span>My Partners ({partners.length})</span>
          </button>

          <button
            onClick={() => setActiveTab('incoming')}
            className={`text-xs font-bold px-4 py-2.5 rounded-xl border whitespace-nowrap transition-all cursor-pointer flex items-center space-x-2 ${
              activeTab === 'incoming'
                ? 'bg-indigo-600 text-white border-indigo-500'
                : 'bg-slate-900 text-gray-400 border-slate-800 hover:text-white'
            }`}
          >
            <span>Incoming Requests</span>
            {incoming.length > 0 && (
              <span className="bg-rose-500 text-white text-[10px] font-extrabold px-1.5 py-0.2 rounded-full">
                {incoming.length}
              </span>
            )}
          </button>

          <button
            onClick={() => setActiveTab('outgoing')}
            className={`text-xs font-bold px-4 py-2.5 rounded-xl border whitespace-nowrap transition-all cursor-pointer flex items-center space-x-2 ${
              activeTab === 'outgoing'
                ? 'bg-indigo-600 text-white border-indigo-500'
                : 'bg-slate-900 text-gray-400 border-slate-800 hover:text-white'
            }`}
          >
            <span>Outgoing Requests ({outgoing.length})</span>
          </button>

          <button
            onClick={() => setActiveTab('search')}
            className={`text-xs font-bold px-4 py-2.5 rounded-xl border whitespace-nowrap transition-all cursor-pointer flex items-center space-x-2 ${
              activeTab === 'search'
                ? 'bg-indigo-600 text-white border-indigo-500'
                : 'bg-slate-900 text-gray-400 border-slate-800 hover:text-white'
            }`}
          >
            <Search className="w-3.5 h-3.5" />
            <span>Find Partners</span>
          </button>
        </div>

        {/* TAB 1: MY PARTNERS */}
        {activeTab === 'partners' && (
          <div>
            {isLoading ? (
              <div className="min-h-[250px] flex items-center justify-center text-gray-400">
                <Loader2 className="w-5 h-5 animate-spin text-indigo-500 mr-2" />
                <span className="text-sm">Loading partners...</span>
              </div>
            ) : partners.length === 0 ? (
              <div className="bg-slate-900/60 border border-slate-800/80 rounded-2xl p-16 text-center space-y-4">
                <Users className="w-12 h-12 text-gray-600 mx-auto" />
                <h3 className="text-base font-bold text-white">No Connected Study Partners</h3>
                <p className="text-xs text-gray-400 max-w-sm mx-auto">
                  Connect with classmates, friends, or exam partners to share study schedules and start shared focus sessions.
                </p>
                <button
                  onClick={() => setActiveTab('search')}
                  className="inline-flex items-center space-x-2 bg-indigo-600 hover:bg-indigo-500 text-white font-bold text-xs px-5 py-2.5 rounded-xl transition-all cursor-pointer"
                >
                  <UserPlus className="w-4 h-4" />
                  <span>Find a Partner</span>
                </button>
              </div>
            ) : (
              <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
                {partners.map((p) => {
                  const initials = `${p.firstName?.[0] || ''}${p.lastName?.[0] || ''}`.toUpperCase() || p.displayName[0].toUpperCase();
                  const presence = getPartnerPresence(p.userId);

                  return (
                    <div
                      key={p.userId}
                      className="bg-slate-900 border border-slate-800 hover:border-slate-700 rounded-2xl p-6 flex flex-col justify-between space-y-5 transition-all shadow-md"
                    >
                      <div className="space-y-4">
                        <div className="flex items-start justify-between">
                          <div className="flex items-center space-x-3">
                            <div className="relative">
                              <div className="w-12 h-12 rounded-2xl bg-indigo-950 border border-indigo-800 flex items-center justify-center text-indigo-300 font-extrabold text-sm shrink-0">
                                {initials}
                              </div>
                              <span
                                className={`absolute -bottom-1 -right-1 w-3.5 h-3.5 rounded-full border-2 border-slate-900 ${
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
                            <div className="min-w-0">
                              <h4 className="text-base font-bold text-white truncate">{p.displayName}</h4>
                              <p className="text-xs text-gray-400">
                                {p.firstName} {p.lastName}
                              </p>
                            </div>
                          </div>

                          {/* Live Presence Status Badge */}
                          {presence?.status === 'STUDYING' ? (
                            <span className="text-[10px] font-bold px-2 py-0.5 rounded-full border bg-emerald-950 text-emerald-300 border-emerald-800 flex items-center space-x-1">
                              <span className="w-1.5 h-1.5 rounded-full bg-emerald-400 animate-pulse" />
                              <span>Studying</span>
                            </span>
                          ) : presence?.status === 'PAUSED' ? (
                            <span className="text-[10px] font-bold px-2 py-0.5 rounded-full border bg-amber-950 text-amber-300 border-amber-800">
                              Paused
                            </span>
                          ) : presence?.status === 'ONLINE' ? (
                            <span className="text-[10px] font-bold px-2 py-0.5 rounded-full border bg-slate-800 text-emerald-400 border-slate-700">
                              ● Online
                            </span>
                          ) : (
                            <span className="text-[10px] font-semibold px-2 py-0.5 rounded-full border bg-slate-950 text-gray-500 border-slate-800">
                              ○ Offline
                            </span>
                          )}
                        </div>

                        {presence?.currentSubjectName && (
                          <div className="bg-slate-950/80 border border-slate-800 rounded-xl px-3 py-2 text-xs flex items-center space-x-2 text-indigo-300">
                            <Sparkles className="w-3.5 h-3.5 text-indigo-400 shrink-0" />
                            <span className="truncate">Focusing on {presence.currentSubjectName}</span>
                          </div>
                        )}

                        {p.institution && (
                          <div className="flex items-center space-x-1.5 text-xs text-gray-400">
                            <Building className="w-3.5 h-3.5 text-gray-500 shrink-0" />
                            <span className="truncate">{p.institution}</span>
                          </div>
                        )}
                      </div>

                      <div className="space-y-3 pt-3 border-t border-slate-800">
                        <div className="flex items-center justify-between">
                          <button
                            onClick={() => setInviteModalPartner(p)}
                            className="inline-flex items-center space-x-1.5 bg-indigo-600 hover:bg-indigo-500 text-white font-bold text-xs px-3 py-1.5 rounded-xl transition-all shadow-sm cursor-pointer"
                          >
                            <Play className="w-3 h-3 fill-current" />
                            <span>Study Together</span>
                          </button>

                          <div className="flex items-center space-x-2">
                            <Link
                              href={`/partner/${p.userId}`}
                              className="text-xs font-semibold text-gray-400 hover:text-white transition-colors"
                            >
                              Profile
                            </Link>
                            <button
                              onClick={() => handleRemove(p.userId, p.displayName)}
                              className="text-gray-500 hover:text-rose-400 p-1.5 rounded-lg hover:bg-slate-800 transition-colors cursor-pointer"
                              title="Disconnect Partner"
                            >
                              <Trash2 className="w-3.5 h-3.5" />
                            </button>
                          </div>
                        </div>
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        )}

        {/* TAB 2: INCOMING REQUESTS */}
        {activeTab === 'incoming' && (
          <div>
            {incoming.length === 0 ? (
              <div className="bg-slate-900/60 border border-slate-800/80 rounded-2xl p-16 text-center space-y-3">
                <CheckCircle2 className="w-12 h-12 text-gray-600 mx-auto" />
                <h3 className="text-base font-bold text-white">No Pending Requests</h3>
                <p className="text-xs text-gray-400">You have no incoming partner requests at the moment.</p>
              </div>
            ) : (
              <div className="space-y-3">
                {incoming.map((req) => {
                  const initials = `${req.senderFirstName?.[0] || ''}${req.senderLastName?.[0] || ''}`.toUpperCase() || req.senderDisplayName[0].toUpperCase();
                  const sentDate = new Date(req.createdAt).toLocaleDateString(undefined, {
                    month: 'short',
                    day: 'numeric',
                    hour: '2-digit',
                    minute: '2-digit',
                  });

                  return (
                    <div
                      key={req.id}
                      className="bg-slate-900 border border-slate-800 rounded-2xl p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4"
                    >
                      <div className="flex items-center space-x-3.5 min-w-0">
                        <div className="w-11 h-11 rounded-xl bg-indigo-950 border border-indigo-800 flex items-center justify-center text-indigo-300 font-extrabold text-sm shrink-0">
                          {initials}
                        </div>
                        <div className="min-w-0 space-y-0.5">
                          <h4 className="text-sm font-bold text-white truncate">{req.senderDisplayName}</h4>
                          <p className="text-xs text-gray-400">
                            {req.senderFirstName} {req.senderLastName}
                            {req.senderInstitution ? ` • ${req.senderInstitution}` : ''}
                          </p>
                          <p className="text-[10px] text-gray-500">Requested {sentDate}</p>
                        </div>
                      </div>

                      <div className="flex items-center space-x-2 shrink-0">
                        <button
                          onClick={() => handleAccept(req.id)}
                          className="flex items-center space-x-1.5 bg-emerald-600 hover:bg-emerald-500 text-white font-bold text-xs px-4 py-2 rounded-xl transition-all cursor-pointer shadow-sm"
                        >
                          <Check className="w-3.5 h-3.5" />
                          <span>Accept</span>
                        </button>
                        <button
                          onClick={() => handleReject(req.id)}
                          className="flex items-center space-x-1.5 bg-slate-800 hover:bg-slate-700 text-gray-300 hover:text-rose-400 font-semibold text-xs px-3.5 py-2 rounded-xl border border-slate-700 transition-all cursor-pointer"
                        >
                          <X className="w-3.5 h-3.5" />
                          <span>Decline</span>
                        </button>
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        )}

        {/* TAB 3: OUTGOING REQUESTS */}
        {activeTab === 'outgoing' && (
          <div>
            {outgoing.length === 0 ? (
              <div className="bg-slate-900/60 border border-slate-800/80 rounded-2xl p-16 text-center space-y-3">
                <Clock className="w-12 h-12 text-gray-600 mx-auto" />
                <h3 className="text-base font-bold text-white">No Outgoing Requests</h3>
                <p className="text-xs text-gray-400">You haven&apos;t sent any pending partner requests.</p>
              </div>
            ) : (
              <div className="space-y-3">
                {outgoing.map((req) => {
                  const initials = `${req.receiverFirstName?.[0] || ''}${req.receiverLastName?.[0] || ''}`.toUpperCase() || req.receiverDisplayName[0].toUpperCase();
                  const sentDate = new Date(req.createdAt).toLocaleDateString(undefined, {
                    month: 'short',
                    day: 'numeric',
                  });

                  return (
                    <div
                      key={req.id}
                      className="bg-slate-900 border border-slate-800 rounded-2xl p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4"
                    >
                      <div className="flex items-center space-x-3.5 min-w-0">
                        <div className="w-11 h-11 rounded-xl bg-slate-950 border border-slate-800 flex items-center justify-center text-gray-400 font-extrabold text-sm shrink-0">
                          {initials}
                        </div>
                        <div className="min-w-0 space-y-0.5">
                          <div className="flex items-center space-x-2">
                            <h4 className="text-sm font-bold text-white truncate">{req.receiverDisplayName}</h4>
                            <span className="text-[10px] font-bold px-2 py-0.2 rounded-full border bg-amber-950 text-amber-300 border-amber-800">
                              Pending
                            </span>
                          </div>
                          <p className="text-xs text-gray-400">
                            {req.receiverFirstName} {req.receiverLastName}
                            {req.receiverInstitution ? ` • ${req.receiverInstitution}` : ''}
                          </p>
                          <p className="text-[10px] text-gray-500">Sent on {sentDate}</p>
                        </div>
                      </div>

                      <button
                        onClick={() => handleCancel(req.id)}
                        className="text-xs font-semibold text-gray-400 hover:text-rose-400 bg-slate-800 hover:bg-slate-700 px-3.5 py-2 rounded-xl border border-slate-700 transition-colors cursor-pointer w-fit"
                      >
                        Cancel Request
                      </button>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        )}

        {/* TAB 4: FIND PARTNERS (SEARCH) */}
        {activeTab === 'search' && (
          <div className="space-y-6">
            <div className="relative">
              <Search className="w-4 h-4 text-gray-400 absolute left-4 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Search by name, email, or institution..."
                className="w-full bg-slate-900 border border-slate-800 rounded-2xl pl-11 pr-4 py-4 text-sm text-white placeholder-gray-500 focus:outline-none focus:border-indigo-500 transition-colors shadow-inner"
              />
              {isSearching && (
                <Loader2 className="w-4 h-4 animate-spin text-indigo-400 absolute right-4 top-1/2 -translate-y-1/2" />
              )}
            </div>

            {searchQuery.trim() === '' ? (
              <div className="bg-slate-900/60 border border-slate-800/80 rounded-2xl p-12 text-center space-y-2 text-gray-400">
                <Search className="w-8 h-8 mx-auto text-gray-600" />
                <h4 className="text-sm font-semibold text-white">Search for Study Partners</h4>
                <p className="text-xs text-gray-500 max-w-sm mx-auto">
                  Type a student&apos;s name, university, or email to find and connect with study partners.
                </p>
              </div>
            ) : searchResults.length === 0 && !isSearching ? (
              <div className="bg-slate-900/60 border border-slate-800/80 rounded-2xl p-12 text-center text-gray-400 text-xs">
                No users found matching &quot;{searchQuery}&quot;.
              </div>
            ) : (
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                {searchResults.map((user) => {
                  const initials = `${user.firstName?.[0] || ''}${user.lastName?.[0] || ''}`.toUpperCase() || user.displayName[0].toUpperCase();

                  return (
                    <div
                      key={user.id}
                      className="bg-slate-900 border border-slate-800 rounded-2xl p-5 flex items-center justify-between gap-4"
                    >
                      <div className="flex items-center space-x-3.5 min-w-0">
                        <div className="w-11 h-11 rounded-xl bg-indigo-950 border border-indigo-800 flex items-center justify-center text-indigo-300 font-extrabold text-sm shrink-0">
                          {initials}
                        </div>
                        <div className="min-w-0 space-y-0.5">
                          <h4 className="text-sm font-bold text-white truncate">{user.displayName}</h4>
                          <p className="text-xs text-gray-400">
                            {user.firstName} {user.lastName}
                          </p>
                          {user.institution && (
                            <p className="text-[11px] text-gray-500 truncate">{user.institution}</p>
                          )}
                        </div>
                      </div>

                      <div className="shrink-0">
                        {user.relationshipStatus === 'CONNECTED' ? (
                          <span className="inline-flex items-center space-x-1 text-xs font-bold text-emerald-400 bg-emerald-950/60 border border-emerald-800/80 px-3 py-1.5 rounded-xl">
                            <UserCheck className="w-3.5 h-3.5" />
                            <span>Connected</span>
                          </span>
                        ) : user.relationshipStatus === 'REQUEST_SENT' ? (
                          <span className="inline-flex items-center space-x-1 text-xs font-semibold text-amber-400 bg-amber-950/60 border border-amber-800/80 px-3 py-1.5 rounded-xl">
                            <Clock className="w-3.5 h-3.5" />
                            <span>Pending</span>
                          </span>
                        ) : user.relationshipStatus === 'REQUEST_RECEIVED' ? (
                          <button
                            onClick={() => {
                              if (user.requestId) handleAccept(user.requestId);
                            }}
                            className="bg-emerald-600 hover:bg-emerald-500 text-white font-bold text-xs px-3.5 py-1.5 rounded-xl transition-all cursor-pointer"
                          >
                            Accept
                          </button>
                        ) : (
                          <button
                            onClick={() => handleSendRequest(user.id)}
                            className="flex items-center space-x-1.5 bg-indigo-600 hover:bg-indigo-500 text-white font-bold text-xs px-4 py-2 rounded-xl transition-all cursor-pointer shadow-sm"
                          >
                            <UserPlus className="w-3.5 h-3.5" />
                            <span>Add Partner</span>
                          </button>
                        )}
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        )}

        {/* START TOGETHER SETUP MODAL */}
        {inviteModalPartner && (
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
                      Study with {inviteModalPartner.displayName}
                    </h3>
                  </div>
                </div>
                <button
                  onClick={() => setInviteModalPartner(null)}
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
                    placeholder="e.g. Complete chapter 4 exercises"
                    className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3.5 py-2.5 text-xs text-white placeholder-gray-500 focus:border-indigo-500 focus:outline-none"
                  />
                </div>
              </div>

              <div className="flex items-center space-x-3 pt-2">
                <button
                  onClick={() => setInviteModalPartner(null)}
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
    </AppLayout>
  );
}
