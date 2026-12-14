export const tools = [
  { id: 'sander', name: 'Orbital sander', spec: '125 mm · Fine finishing' },
  { id: 'drill', name: 'Cordless drill', spec: '18 V · Battery included' },
  { id: 'level', name: 'Spirit level', spec: '60 cm · Magnetic base' }
];

export const LIMIT = 120;
export type Loan = { toolId: string; borrower: string; pickupNote?: string };
export type Receipt = { reference: string };
export const endpoint = './api/requests';
export const failure = 'Request failed. Your entries are still here. Turn off simulation and try again.';

export function loan(toolId: string, borrower: string, pickupNote: string): Loan {
  return { toolId, borrower: borrower.trim(), ...(pickupNote ? { pickupNote } : {}) };
}
