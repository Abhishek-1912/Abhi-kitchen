export interface AddressDraft {
  label: string;
  houseNo: string;
  street: string;
  landmark: string;
  city: string;
  state: string;
  pincode: string;
}

/** A quick check before asking the server, which has the final say. */
export function addressProblems(draft: AddressDraft): Partial<AddressDraft> {
  const problems: Partial<AddressDraft> = {};
  if (!draft.houseNo.trim()) problems.houseNo = 'Enter the house or flat number';
  if (!draft.street.trim()) problems.street = 'Enter the street and area';
  if (!draft.city.trim()) problems.city = 'Enter the city';
  if (!draft.state.trim()) problems.state = 'Enter the state';
  if (!/^[1-9]\d{5}$/.test(draft.pincode.trim())) problems.pincode = 'Enter a 6-digit PIN code';
  return problems;
}

export const searchText = (draft: AddressDraft) =>
  [draft.houseNo, draft.street, draft.city, draft.state, draft.pincode, 'India'].map((part) => part.trim()).filter(Boolean).join(', ');
