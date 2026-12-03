import type { AddonGroup } from '@abhikitchen/api-client';

/** The next selection after a tap, honouring the group's limit. */
export function toggleAddon(group: AddonGroup, selected: string[], addonId: string): string[] {
  const inGroup = new Set(group.addons.map((a) => a.id));
  if (selected.includes(addonId)) return selected.filter((id) => id !== addonId);
  if (group.maxSelect === 1) return [...selected.filter((id) => !inGroup.has(id)), addonId];
  const chosen = selected.filter((id) => inGroup.has(id)).length;
  return chosen >= group.maxSelect ? selected : [...selected, addonId];
}

/** What still has to be chosen before the dish can go in the cart. The server checks the same rules. */
export function addonProblem(groups: AddonGroup[], selected: string[]): string | null {
  for (const group of groups) {
    const chosen = group.addons.filter((a) => selected.includes(a.id)).length;
    if (chosen < group.minSelect) return `Choose ${group.minSelect} from ${group.name}`;
  }
  return null;
}

export function groupRule(group: AddonGroup): string {
  if (group.minSelect === 0) return `Optional · up to ${group.maxSelect}`;
  if (group.minSelect === group.maxSelect) return `Required · choose ${group.minSelect}`;
  return `Required · choose ${group.minSelect} to ${group.maxSelect}`;
}
