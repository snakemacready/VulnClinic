import { createContext, useContext } from 'react';

export const UserCtx = createContext({ user: null, setUser: () => {} });
export const useUser = () => useContext(UserCtx);

export const STAFF = ['NURSE', 'DOCTOR', 'BILLING', 'ADMIN'];
export const isStaff = (u) => !!u && STAFF.includes(u.role);
