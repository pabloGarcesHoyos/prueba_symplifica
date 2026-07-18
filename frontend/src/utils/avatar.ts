// A small, fixed palette that stays within the app's color language (teal +
// terracotta family plus a couple of complementary tones) instead of
// generating arbitrary/clashing hues from a hash.
const AVATAR_PALETTE = ['#2A6F6F', '#E8823B', '#5B7DB1', '#B15B8F', '#6FA05A', '#C0392B', '#8B6FB1', '#3A8FA0']

export function getInitials(name: string): string {
  const parts = name.trim().split(/\s+/).filter(Boolean)
  if (parts.length === 0) return '?'
  if (parts.length === 1) return parts[0]!.slice(0, 2).toUpperCase()
  return (parts[0]![0] + parts[parts.length - 1]![0]).toUpperCase()
}

/** Deterministic: the same name always maps to the same color. */
export function getAvatarColor(name: string): string {
  let hash = 0
  for (let i = 0; i < name.length; i++) {
    hash = (hash << 5) - hash + name.charCodeAt(i)
    hash |= 0
  }
  const index = Math.abs(hash) % AVATAR_PALETTE.length
  return AVATAR_PALETTE[index]!
}
