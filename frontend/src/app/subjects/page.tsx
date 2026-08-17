'use client';

import React, { useState, useEffect } from 'react';
import { AppLayout } from '@/components/layout/AppLayout';
import {
  getSubjects,
  createSubject,
  updateSubject,
  deleteSubject,
  SubjectDto,
  SubjectCategory
} from '@/lib/api/client';
import {
  BookMarked,
  Plus,
  Pencil,
  Trash2,
  AlertCircle,
  Loader2,
  Tag,
  X,
  CheckCircle2
} from 'lucide-react';

export default function SubjectsPage() {
  const [subjects, setSubjects] = useState<SubjectDto[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  // Modal State
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingSubject, setEditingSubject] = useState<SubjectDto | null>(null);
  const [isDeletingId, setIsDeletingId] = useState<string | null>(null);

  // Form State
  const [formData, setFormData] = useState({
    name: '',
    code: '',
    colorCode: '#4F46E5',
    category: 'ACADEMIC' as SubjectCategory,
  });
  const [isSubmitting, setIsSubmitting] = useState(false);

  const presetColors = [
    '#4F46E5', // Indigo
    '#0284C7', // Sky Blue
    '#10B981', // Emerald
    '#F59E0B', // Amber
    '#EF4444', // Red
    '#8B5CF6', // Purple
    '#EC4899', // Pink
    '#64748B', // Slate
  ];

  const fetchUserSubjects = async () => {
    setIsLoading(true);
    setError(null);
    try {
      const res = await getSubjects();
      setSubjects(res.data);
    } catch (err: unknown) {
      if (err instanceof Error) {
        setError(err.message);
      } else {
        setError('Failed to fetch subjects');
      }
    } finally {
      setIsLoading(false);
    }
  };

  useEffect(() => {
    fetchUserSubjects();
  }, []);

  const openAddModal = () => {
    setEditingSubject(null);
    setFormData({
      name: '',
      code: '',
      colorCode: '#4F46E5',
      category: 'ACADEMIC',
    });
    setIsModalOpen(true);
  };

  const openEditModal = (subject: SubjectDto) => {
    setEditingSubject(subject);
    setFormData({
      name: subject.name,
      code: subject.code || '',
      colorCode: subject.colorCode || '#4F46E5',
      category: subject.category || 'ACADEMIC',
    });
    setIsModalOpen(true);
  };

  const handleFormSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setIsSubmitting(true);
    setError(null);
    setSuccess(null);

    try {
      if (editingSubject) {
        await updateSubject(editingSubject.id, formData);
        setSuccess(`Subject "${formData.name}" updated successfully`);
      } else {
        await createSubject(formData);
        setSuccess(`Subject "${formData.name}" created successfully`);
      }
      setIsModalOpen(false);
      await fetchUserSubjects();
    } catch (err: unknown) {
      if (err instanceof Error) {
        setError(err.message);
      } else {
        setError('Failed to save subject');
      }
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleDelete = async (id: string, name: string) => {
    if (!window.confirm(`Are you sure you want to delete the subject "${name}"? This action cannot be undone.`)) {
      return;
    }

    setIsDeletingId(id);
    setError(null);
    setSuccess(null);
    try {
      await deleteSubject(id);
      setSuccess(`Subject "${name}" deleted successfully`);
      await fetchUserSubjects();
    } catch (err: unknown) {
      if (err instanceof Error) {
        setError(err.message);
      } else {
        setError('Failed to delete subject');
      }
    } finally {
      setIsDeletingId(null);
    }
  };

  const categoryBadges: Record<SubjectCategory, { label: string; style: string }> = {
    ACADEMIC: { label: 'Academic', style: 'bg-indigo-950/80 text-indigo-300 border-indigo-800/60' },
    COMPETITIVE: { label: 'Competitive Exam', style: 'bg-amber-950/80 text-amber-300 border-amber-800/60' },
    SKILL: { label: 'Skill / Tech', style: 'bg-emerald-950/80 text-emerald-300 border-emerald-800/60' },
    PERSONAL: { label: 'Personal Project', style: 'bg-sky-950/80 text-sky-300 border-sky-800/60' },
  };

  return (
    <AppLayout>
      <div className="space-y-6">
        {/* Page Header */}
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div className="space-y-1">
            <h2 className="text-2xl font-bold text-white tracking-tight">My Subjects</h2>
            <p className="text-xs text-gray-400">Organize subjects, course modules, and learning categories</p>
          </div>

          <button
            onClick={openAddModal}
            className="inline-flex items-center space-x-2 bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-semibold px-4 py-2.5 rounded-lg transition-colors cursor-pointer w-fit"
          >
            <Plus className="w-4 h-4" />
            <span>Add New Subject</span>
          </button>
        </div>

        {/* Success / Error Alerts */}
        {success && (
          <div className="bg-emerald-950/60 border border-emerald-800/60 rounded-xl p-4 flex items-center space-x-3 text-xs text-emerald-300">
            <CheckCircle2 className="w-4 h-4 text-emerald-400 shrink-0" />
            <span>{success}</span>
          </div>
        )}

        {error && (
          <div className="bg-rose-950/60 border border-rose-800/60 rounded-xl p-4 flex items-center space-x-3 text-xs text-rose-300">
            <AlertCircle className="w-4 h-4 text-rose-400 shrink-0" />
            <span>{error}</span>
          </div>
        )}

        {/* Subjects Content Area */}
        {isLoading ? (
          <div className="min-h-[300px] flex items-center justify-center text-gray-400 text-sm">
            <div className="flex items-center space-x-2">
              <Loader2 className="w-5 h-5 animate-spin text-indigo-500" />
              <span>Loading subjects...</span>
            </div>
          </div>
        ) : subjects.length === 0 ? (
          <div className="bg-slate-900/60 border border-slate-800/80 rounded-2xl p-12 text-center space-y-4">
            <div className="w-14 h-14 rounded-2xl bg-indigo-950/80 border border-indigo-800/80 flex items-center justify-center text-indigo-400 mx-auto">
              <BookMarked className="w-7 h-7" />
            </div>
            <div className="space-y-1 max-w-sm mx-auto">
              <h3 className="text-base font-bold text-white">No Subjects Added Yet</h3>
              <p className="text-xs text-gray-400">
                Add your first subject to start organizing your study material and tracking focus hours.
              </p>
            </div>
            <button
              onClick={openAddModal}
              className="inline-flex items-center space-x-2 bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-semibold px-4 py-2.5 rounded-lg transition-colors cursor-pointer"
            >
              <Plus className="w-4 h-4" />
              <span>Add Your First Subject</span>
            </button>
          </div>
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
            {subjects.map((subject) => {
              const catBadge = categoryBadges[subject.category] || categoryBadges.ACADEMIC;

              return (
                <div
                  key={subject.id}
                  className="bg-slate-900 border border-slate-800 rounded-xl p-6 flex flex-col justify-between space-y-4 hover:border-slate-700 transition-all duration-200 shadow-md relative group"
                >
                  <div className="space-y-3">
                    <div className="flex items-center justify-between">
                      <div className="flex items-center space-x-2">
                        <div
                          className="w-3.5 h-3.5 rounded-full border border-white/20 shrink-0"
                          style={{ backgroundColor: subject.colorCode || '#4F46E5' }}
                        />
                        {subject.code && (
                          <span className="text-[11px] font-mono font-bold text-gray-400">
                            {subject.code}
                          </span>
                        )}
                      </div>

                      <span className={`text-[10px] font-semibold px-2 py-0.5 rounded-full border ${catBadge.style}`}>
                        {catBadge.label}
                      </span>
                    </div>

                    <h3 className="text-base font-bold text-white">{subject.name}</h3>
                  </div>

                  <div className="flex items-center justify-between pt-4 border-t border-slate-800/80">
                    <span className="text-[11px] text-gray-500">
                      Created {new Date(subject.createdAt).toLocaleDateString()}
                    </span>

                    <div className="flex items-center space-x-2">
                      <button
                        onClick={() => openEditModal(subject)}
                        className="p-1.5 rounded-md text-gray-400 hover:text-white hover:bg-slate-800 transition-colors cursor-pointer"
                        title="Edit Subject"
                      >
                        <Pencil className="w-3.5 h-3.5" />
                      </button>

                      <button
                        onClick={() => handleDelete(subject.id, subject.name)}
                        disabled={isDeletingId === subject.id}
                        className="p-1.5 rounded-md text-rose-400 hover:bg-rose-950/40 transition-colors cursor-pointer disabled:opacity-50"
                        title="Delete Subject"
                      >
                        {isDeletingId === subject.id ? (
                          <Loader2 className="w-3.5 h-3.5 animate-spin" />
                        ) : (
                          <Trash2 className="w-3.5 h-3.5" />
                        )}
                      </button>
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        )}

        {/* Add / Edit Modal */}
        {isModalOpen && (
          <div className="fixed inset-0 z-50 bg-black/70 backdrop-blur-sm flex items-center justify-center p-4">
            <div className="bg-slate-900 border border-slate-800 rounded-2xl p-6 sm:p-8 w-full max-w-md space-y-6 shadow-2xl relative">
              <div className="flex items-center justify-between border-b border-slate-800 pb-4">
                <h3 className="text-lg font-bold text-white">
                  {editingSubject ? 'Edit Subject' : 'Add New Subject'}
                </h3>
                <button
                  onClick={() => setIsModalOpen(false)}
                  className="p-1.5 rounded-lg text-gray-400 hover:text-white hover:bg-slate-800"
                >
                  <X className="w-5 h-5" />
                </button>
              </div>

              <form onSubmit={handleFormSubmit} className="space-y-4">
                <div className="space-y-1.5">
                  <label className="text-xs font-medium text-gray-300">Subject Name</label>
                  <input
                    type="text"
                    required
                    value={formData.name}
                    onChange={(e) => setFormData({ ...formData, name: e.target.value })}
                    placeholder="e.g. Data Structures & Algorithms"
                    className="w-full bg-slate-950/80 border border-slate-800 rounded-lg px-3.5 py-2.5 text-sm text-white focus:outline-none focus:border-indigo-500"
                  />
                </div>

                <div className="grid grid-cols-2 gap-4">
                  <div className="space-y-1.5">
                    <label className="text-xs font-medium text-gray-300">Course Code (Optional)</label>
                    <input
                      type="text"
                      value={formData.code}
                      onChange={(e) => setFormData({ ...formData, code: e.target.value })}
                      placeholder="e.g. CS201"
                      className="w-full bg-slate-950/80 border border-slate-800 rounded-lg px-3.5 py-2.5 text-sm text-white focus:outline-none focus:border-indigo-500"
                    />
                  </div>

                  <div className="space-y-1.5">
                    <label className="text-xs font-medium text-gray-300">Category</label>
                    <select
                      value={formData.category}
                      onChange={(e) => setFormData({ ...formData, category: e.target.value as SubjectCategory })}
                      className="w-full bg-slate-950/80 border border-slate-800 rounded-lg px-3.5 py-2.5 text-sm text-white focus:outline-none focus:border-indigo-500"
                    >
                      <option value="ACADEMIC">Academic</option>
                      <option value="COMPETITIVE">Competitive Exam</option>
                      <option value="SKILL">Skill / Tech</option>
                      <option value="PERSONAL">Personal Project</option>
                    </select>
                  </div>
                </div>

                {/* Color Code Selector */}
                <div className="space-y-2">
                  <label className="text-xs font-medium text-gray-300 flex items-center space-x-1.5">
                    <Tag className="w-3.5 h-3.5 text-indigo-400" />
                    <span>Color Theme</span>
                  </label>
                  <div className="flex items-center space-x-2">
                    {presetColors.map((color) => (
                      <button
                        key={color}
                        type="button"
                        onClick={() => setFormData({ ...formData, colorCode: color })}
                        className={`w-7 h-7 rounded-full transition-transform cursor-pointer ${
                          formData.colorCode === color ? 'scale-125 ring-2 ring-indigo-400 ring-offset-2 ring-offset-slate-900' : 'hover:scale-110'
                        }`}
                        style={{ backgroundColor: color }}
                      />
                    ))}
                  </div>
                </div>

                <div className="flex items-center justify-end space-x-3 pt-4 border-t border-slate-800">
                  <button
                    type="button"
                    onClick={() => setIsModalOpen(false)}
                    className="px-4 py-2.5 rounded-lg border border-slate-700 bg-slate-800 hover:bg-slate-700 text-xs font-semibold text-gray-300 cursor-pointer"
                  >
                    Cancel
                  </button>

                  <button
                    type="submit"
                    disabled={isSubmitting}
                    className="inline-flex items-center space-x-2 px-5 py-2.5 rounded-lg bg-indigo-600 hover:bg-indigo-500 disabled:opacity-50 text-xs font-semibold text-white cursor-pointer"
                  >
                    {isSubmitting ? (
                      <Loader2 className="w-4 h-4 animate-spin" />
                    ) : (
                      <span>{editingSubject ? 'Save Changes' : 'Create Subject'}</span>
                    )}
                  </button>
                </div>
              </form>
            </div>
          </div>
        )}
      </div>
    </AppLayout>
  );
}
