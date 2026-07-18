<template>
  <div class="skeleton-card" aria-hidden="true">
    <div class="skeleton-card__avatar skeleton-pulse" />
    <div class="skeleton-card__lines">
      <div class="skeleton-line skeleton-pulse" style="width: 65%" />
      <div class="skeleton-line skeleton-pulse" style="width: 45%" />
      <div class="skeleton-line skeleton-pulse" style="width: 55%" />
    </div>
  </div>
</template>

<style scoped>
.skeleton-card {
  padding: var(--space-5);
  border-radius: var(--radius-lg);
  border: 1px solid var(--color-border);
  background: var(--color-surface);
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}

.skeleton-card__avatar {
  width: 3rem;
  height: 3rem;
  border-radius: 50%;
}

.skeleton-card__lines {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}

.skeleton-line {
  height: 0.75rem;
  border-radius: var(--radius-full);
}

.skeleton-pulse {
  background: linear-gradient(90deg, var(--color-border) 25%, #f0ede4 37%, var(--color-border) 63%);
  background-size: 400% 100%;
  animation: skeleton-shimmer 1.4s ease infinite;
}

@keyframes skeleton-shimmer {
  0% {
    background-position: 100% 50%;
  }
  100% {
    background-position: 0 50%;
  }
}
</style>
