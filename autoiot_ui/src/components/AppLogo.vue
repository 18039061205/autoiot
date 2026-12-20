<template>
  <span class="app-logo" aria-hidden="true">
    <span class="app-logo-core"></span>
    <span class="app-logo-ring app-logo-ring-one"></span>
    <span class="app-logo-ring app-logo-ring-two"></span>
  </span>
</template>

<style scoped>
.app-logo {
  position: relative;
  display: inline-grid;
  width: 34px;
  height: 34px;
  flex: 0 0 34px;
  place-items: center;
  overflow: hidden;
  border-radius: 11px;
  background: #111113;
  box-shadow:
    0 7px 20px rgba(0, 0, 0, 0.18),
    inset 0 1px 0 rgba(255, 255, 255, 0.16);
}

.app-logo-core {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #fff;
  box-shadow: 0 0 14px rgba(255, 255, 255, 0.8);
}

.app-logo-ring {
  position: absolute;
  border: 1.5px solid rgba(255, 255, 255, 0.88);
  border-radius: 50%;
}

.app-logo-ring-one {
  width: 19px;
  height: 19px;
  border-right-color: transparent;
  transform: rotate(-28deg);
}

.app-logo-ring-two {
  width: 28px;
  height: 28px;
  border-left-color: transparent;
  border-bottom-color: rgba(61, 164, 255, 0.95);
  transform: rotate(24deg);
}
</style>
