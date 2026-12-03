import { describe, expect, it } from 'vitest';
import { addressProblems, searchText } from './address';

const good = { label: 'Home', houseNo: '12', street: '100ft Road', landmark: '', city: 'Bengaluru', state: 'Karnataka', pincode: '560038' };

describe('address checks', () => {
  it('passes a complete address', () => {
    expect(addressProblems(good)).toEqual({});
  });
  it('names each missing part', () => {
    expect(Object.keys(addressProblems({ ...good, houseNo: ' ', city: '', pincode: '56' }))).toEqual(['houseNo', 'city', 'pincode']);
  });
  it('searches with the parts a geocoder understands', () => {
    expect(searchText(good)).toBe('12, 100ft Road, Bengaluru, Karnataka, 560038, India');
  });
});
