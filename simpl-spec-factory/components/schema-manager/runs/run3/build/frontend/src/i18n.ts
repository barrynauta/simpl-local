import { i18n, registerLocaleMessages } from '@simpl/vue-components'

/** The shared vue-i18n instance of @simpl/vue-components, with the texts of this application. */
registerLocaleMessages(import.meta.glob('./locales/*.json', { eager: true }))

export { i18n }
