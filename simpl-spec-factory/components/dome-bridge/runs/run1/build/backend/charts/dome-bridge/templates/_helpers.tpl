{{- define "dome-bridge.labels" -}}
app.kubernetes.io/name: dome-bridge
app.kubernetes.io/instance: {{ .Release.Name }}
{{- end }}
