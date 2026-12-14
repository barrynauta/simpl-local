/** Keyboard support of an ARIA tablist (arrow keys, Home, End): selects and focuses the new tab. */
export function handleTabKeydown(event: KeyboardEvent, tabIds: readonly string[], currentIndex: number, select: (index: number) => void): void {
  if (tabIds.length === 0) {
    return;
  }
  let next = currentIndex;
  switch (event.key) {
    case 'ArrowRight':
      next = (currentIndex + 1) % tabIds.length;
      break;
    case 'ArrowLeft':
      next = (currentIndex - 1 + tabIds.length) % tabIds.length;
      break;
    case 'Home':
      next = 0;
      break;
    case 'End':
      next = tabIds.length - 1;
      break;
    default:
      return;
  }
  event.preventDefault();
  select(next);
  const id = tabIds[next];
  if (id) {
    setTimeout(() => {
      document.getElementById(id)?.focus();
    });
  }
}
