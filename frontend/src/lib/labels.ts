import type { ProductCategory, SkinConcern, SkinType } from '../api/types';

export const SKIN_TYPES: SkinType[] = ['NORMAL', 'DRY', 'OILY', 'COMBINATION', 'SENSITIVE'];
export const CONCERNS: SkinConcern[] = ['ACNE', 'REDNESS', 'HYPERPIGMENTATION', 'WRINKLES'];
export const CATEGORIES: ProductCategory[] = [
  'CLEANSER',
  'TONER',
  'SERUM',
  'MOISTURIZER',
  'SUNSCREEN',
  'EXFOLIANT',
  'MASK',
  'TREATMENT',
];

export const skinTypeLabel: Record<SkinType, string> = {
  NORMAL: 'Normală',
  DRY: 'Uscată',
  OILY: 'Grasă',
  COMBINATION: 'Mixtă',
  SENSITIVE: 'Sensibilă',
};

export const skinTypeDescription: Record<SkinType, string> = {
  NORMAL: 'Echilibrată, cu pori fini și puține imperfecțiuni. Ține rutina simplă și constantă.',
  DRY: 'Tinde să se simtă strânsă și poate prezenta descuamări. Are nevoie de hidratare și protecția barierei.',
  OILY: 'Produce sebum în exces, cu luciu și pori vizibili. Preferă texturi lejere, non-comedogene.',
  COMBINATION: 'Zona T mai grasă, obrajii normali sau uscați. Tratează zonele diferit.',
  SENSITIVE: 'Reactivă la produse și factori externi. Alege formule blânde, fără parfum.',
};

export const concernLabel: Record<SkinConcern, string> = {
  ACNE: 'Acnee',
  REDNESS: 'Roșeață',
  HYPERPIGMENTATION: 'Pete pigmentare',
  WRINKLES: 'Riduri fine',
};

export const concernColor: Record<SkinConcern, string> = {
  ACNE: '#c07a6b',
  REDNESS: '#d0897a',
  HYPERPIGMENTATION: '#c39a5f',
  WRINKLES: '#7f9a80',
};

export const categoryLabel: Record<ProductCategory, string> = {
  CLEANSER: 'Demachiant',
  TONER: 'Toner',
  SERUM: 'Ser',
  MOISTURIZER: 'Cremă hidratantă',
  SUNSCREEN: 'Protecție solară',
  EXFOLIANT: 'Exfoliant',
  MASK: 'Mască',
  TREATMENT: 'Tratament',
};

export const categoryTint: Record<ProductCategory, [string, string]> = {
  CLEANSER: ['#eef3ec', '#d9e5d6'],
  TONER: ['#f0f1f7', '#dde0ee'],
  SERUM: ['#fbf0ec', '#f2d7cf'],
  MOISTURIZER: ['#f8f0e3', '#eedcbf'],
  SUNSCREEN: ['#fdf5dd', '#f5e2a8'],
  EXFOLIANT: ['#f3ece6', '#e3d3c5'],
  MASK: ['#eef3ec', '#cfdccb'],
  TREATMENT: ['#f6e3dd', '#e9c2b6'],
};
