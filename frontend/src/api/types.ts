export type Role = 'USER' | 'ADMIN';
export type AuthProvider = 'LOCAL' | 'GOOGLE';
export type SkinType = 'NORMAL' | 'DRY' | 'OILY' | 'COMBINATION' | 'SENSITIVE';
export type SkinConcern = 'ACNE' | 'REDNESS' | 'HYPERPIGMENTATION' | 'WRINKLES';
export type ProductCategory =
  | 'CLEANSER'
  | 'TONER'
  | 'SERUM'
  | 'MOISTURIZER'
  | 'SUNSCREEN'
  | 'EXFOLIANT'
  | 'MASK'
  | 'TREATMENT';
export type ContentStatus = 'VISIBLE' | 'HIDDEN';
export type ReportTarget = 'POST' | 'COMMENT';
export type ReportStatus = 'OPEN' | 'RESOLVED' | 'DISMISSED';

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface User {
  id: number;
  email: string;
  displayName: string;
  avatarUrl: string | null;
  role: Role;
  provider: AuthProvider;
  enabled: boolean;
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  user: User;
}

export interface Author {
  id: number;
  displayName: string;
  avatarUrl: string | null;
}

export interface Condition {
  condition: SkinConcern;
  confidence: number;
}

export interface Product {
  id: number;
  name: string;
  brand: string;
  category: ProductCategory;
  description: string | null;
  keyIngredients: string | null;
  imageUrl: string | null;
  productUrl: string | null;
  active: boolean;
  skinTypes: SkinType[];
  concerns: SkinConcern[];
}

export interface AnalysisSummary {
  id: number;
  skinType: SkinType;
  skinTypeConfidence: number;
  conditions: Condition[];
  imageUrl: string;
  createdAt: string;
}

export interface Analysis extends AnalysisSummary {
  recommendations: string[];
  recommendedProducts: Product[];
  modelVersion: string | null;
  disclaimer: string;
}

export interface Conversation {
  id: number;
  title: string;
  createdAt: string;
  updatedAt: string;
}

export interface ChatMessage {
  id: number;
  role: 'USER' | 'ASSISTANT';
  content: string;
  createdAt: string;
}

export interface Exchange {
  userMessage: ChatMessage;
  assistantMessage: ChatMessage;
}

export interface PostSummary {
  id: number;
  title: string;
  excerpt: string;
  author: Author;
  status: ContentStatus;
  likeCount: number;
  commentCount: number;
  likedByMe: boolean;
  createdAt: string;
}

export interface PostDetail extends Omit<PostSummary, 'excerpt'> {
  content: string;
  updatedAt: string;
}

export interface Comment {
  id: number;
  postId: number;
  content: string;
  author: Author;
  status: ContentStatus;
  createdAt: string;
  updatedAt: string;
}

export interface Stats {
  totalUsers: number;
  adminUsers: number;
  totalAnalyses: number;
  totalPosts: number;
  hiddenPosts: number;
  totalComments: number;
  openReports: number;
  analysesBySkinType: Partial<Record<SkinType, number>>;
  analysesByCondition: Partial<Record<SkinConcern, number>>;
}

export interface AdminReport {
  id: number;
  targetType: ReportTarget;
  targetId: number;
  postId: number | null;
  targetPreview: string | null;
  targetStatus: ContentStatus | null;
  targetAuthor: Author | null;
  reason: string;
  status: ReportStatus;
  reporter: Author;
  resolvedBy: Author | null;
  resolvedAt: string | null;
  createdAt: string;
}

export interface ProductInput {
  name: string;
  brand: string;
  category: ProductCategory;
  description?: string | null;
  keyIngredients?: string | null;
  imageUrl?: string | null;
  productUrl?: string | null;
  active: boolean;
  skinTypes: SkinType[];
  concerns: SkinConcern[];
}
