<template>
  <video ref="player" v-show="playing" muted playsinline @playing.once="started" @ended="finish" @error="finish" />
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'

const props = defineProps({ src: String })
const emit = defineEmits(['done'])
const player = ref(null)
const playing = ref(false)
let timer

function finish() {
  emit('done')
}

function started() {
  playing.value = true
  clearTimeout(timer)
  timer = setTimeout(finish, 5000)
}

onMounted(() => {
  timer = setTimeout(finish, 5000)
  player.value.muted = true
  player.value.src = props.src
  player.value.play().catch(finish)
})

onBeforeUnmount(() => {
  finish()
  clearTimeout(timer)
  player.value.pause()
  player.value.removeAttribute('src')
  player.value.load()
})
</script>

<style scoped>
video { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; }
</style>
