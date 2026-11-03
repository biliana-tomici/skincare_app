import { api, API_URL } from './client';
import type {
  AdminReport,
  Analysis,
  AnalysisSummary,
  AuthResponse,
  ChatMessage,
  Comment,
  ContentStatus,
  Conversation,
  Exchange,
  Page,
  PostDetail,
  PostSummary,
  Product,
  ProductCategory,
  ProductInput,
  ReportStatus,
  ReportTarget,
  Role,
  SkinConcern,
  SkinType,
  Stats,
  User,
} from './types';

export const googleLoginUrl = `${API_URL}/oauth2/authorization/google`;

export const authApi = {
  login: (email: string, password: string) =>
    api<AuthResponse>('/api/auth/login', { method: 'POST', body: { email, password } }),
  register: (email: string, password: string, displayName: string) =>
    api<AuthResponse>('/api/auth/register', { method: 'POST', body: { email, password, displayName } }),
  me: () => api<User>('/api/auth/me'),
  updateProfile: (body: {
    displayName: string;
    avatarUrl?: string | null;
    newPassword?: string;
    currentPassword?: string;
  }) => api<User>('/api/users/me', { method: 'PUT', body }),
};

export const analysisApi = {
  create: (file: File) => {
    const form = new FormData();
    form.append('file', file);
    return api<Analysis>('/api/analyses', { method: 'POST', body: form });
  },
  list: (page = 0, size = 12) => api<Page<AnalysisSummary>>('/api/analyses', { query: { page, size } }),
  get: (id: number) => api<Analysis>(`/api/analyses/${id}`),
  remove: (id: number) => api<void>(`/api/analyses/${id}`, { method: 'DELETE' }),
};

export const chatApi = {
  conversations: () => api<Page<Conversation>>('/api/chat/conversations', { query: { size: 50 } }),
  create: () => api<Conversation>('/api/chat/conversations', { method: 'POST' }),
  remove: (id: number) => api<void>(`/api/chat/conversations/${id}`, { method: 'DELETE' }),
  messages: (id: number) => api<ChatMessage[]>(`/api/chat/conversations/${id}/messages`),
  send: (id: number, content: string) =>
    api<Exchange>(`/api/chat/conversations/${id}/messages`, { method: 'POST', body: { content } }),
};

export const forumApi = {
  posts: (q: string, page = 0) => api<Page<PostSummary>>('/api/forum/posts', { query: { q, page, size: 10 } }),
  post: (id: number) => api<PostDetail>(`/api/forum/posts/${id}`),
  create: (title: string, content: string) =>
    api<PostDetail>('/api/forum/posts', { method: 'POST', body: { title, content } }),
  update: (id: number, title: string, content: string) =>
    api<PostDetail>(`/api/forum/posts/${id}`, { method: 'PUT', body: { title, content } }),
  remove: (id: number) => api<void>(`/api/forum/posts/${id}`, { method: 'DELETE' }),
  like: (id: number) => api<{ liked: boolean; likeCount: number }>(`/api/forum/posts/${id}/like`, { method: 'POST' }),
  comments: (id: number) => api<Page<Comment>>(`/api/forum/posts/${id}/comments`, { query: { size: 100 } }),
  comment: (id: number, content: string) =>
    api<Comment>(`/api/forum/posts/${id}/comments`, { method: 'POST', body: { content } }),
  removeComment: (id: number) => api<void>(`/api/forum/comments/${id}`, { method: 'DELETE' }),
  report: (targetType: ReportTarget, targetId: number, reason: string) =>
    api<void>('/api/forum/reports', { method: 'POST', body: { targetType, targetId, reason } }),
};

export interface ProductFilters {
  skinType?: SkinType | '';
  concern?: SkinConcern | '';
  category?: ProductCategory | '';
  q?: string;
  page?: number;
}

export const productApi = {
  list: (filters: ProductFilters) =>
    api<Page<Product>>('/api/products', { query: { ...filters, size: 24 } }),
};

export const adminApi = {
  stats: () => api<Stats>('/api/admin/stats'),
  users: (q: string, page = 0) => api<Page<User>>('/api/admin/users', { query: { q, page, size: 15 } }),
  updateUser: (id: number, body: { role?: Role; enabled?: boolean }) =>
    api<User>(`/api/admin/users/${id}`, { method: 'PATCH', body }),
  deleteUser: (id: number) => api<void>(`/api/admin/users/${id}`, { method: 'DELETE' }),
  reports: (status: ReportStatus | '', page = 0) =>
    api<Page<AdminReport>>('/api/admin/reports', { query: { status, page, size: 15 } }),
  resolveReport: (id: number, status: ReportStatus, hideContent: boolean) =>
    api<AdminReport>(`/api/admin/reports/${id}`, { method: 'PATCH', body: { status, hideContent } }),
  posts: (q: string, status: ContentStatus | '', page = 0) =>
    api<Page<PostSummary>>('/api/admin/posts', { query: { q, status, page, size: 15 } }),
  setPostStatus: (id: number, status: ContentStatus) =>
    api<void>(`/api/admin/posts/${id}/status`, { method: 'PATCH', body: { status } }),
  deletePost: (id: number) => api<void>(`/api/admin/posts/${id}`, { method: 'DELETE' }),
  comments: (status: ContentStatus | '', page = 0) =>
    api<Page<Comment>>('/api/admin/comments', { query: { status, page, size: 15 } }),
  setCommentStatus: (id: number, status: ContentStatus) =>
    api<void>(`/api/admin/comments/${id}/status`, { method: 'PATCH', body: { status } }),
  deleteComment: (id: number) => api<void>(`/api/admin/comments/${id}`, { method: 'DELETE' }),
  products: (q: string, page = 0) => api<Page<Product>>('/api/admin/products', { query: { q, page, size: 15 } }),
  createProduct: (body: ProductInput) => api<Product>('/api/admin/products', { method: 'POST', body }),
  updateProduct: (id: number, body: ProductInput) =>
    api<Product>(`/api/admin/products/${id}`, { method: 'PUT', body }),
  deleteProduct: (id: number) => api<void>(`/api/admin/products/${id}`, { method: 'DELETE' }),
};
