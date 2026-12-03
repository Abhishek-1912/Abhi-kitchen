import type { Me } from '@abhikitchen/api-client';
import { createContext, useContext } from 'react';

export const MeContext = createContext<Me | null>(null);

/** The signed-in admin or staff member. Only used inside the signed-in part of the app. */
export const useMe = () => useContext(MeContext)!;
