import type { App } from 'vue'
import { useEmployeeStore } from '@/stores/employee'

export function installPermDirective(app: App) {
  app.directive('perm', {
    mounted(el: HTMLElement, binding: { value: string }) {
      const store = useEmployeeStore()
      if (!store.hasPerm(binding.value)) {
        el.parentNode?.removeChild(el)
      }
    }
  })
}
