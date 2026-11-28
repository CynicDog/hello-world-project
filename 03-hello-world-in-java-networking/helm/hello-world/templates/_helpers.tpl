{{- define "hello-world.labels" -}}
app.kubernetes.io/instance: {{ .Release.Name }}
app.kubernetes.io/managed-by: {{ .Release.Service }}
helm.sh/chart: {{ .Chart.Name }}-{{ .Chart.Version }}
{{- end -}}

{{- define "hello-world.greeter.name" -}}
{{ .Release.Name }}-greeter
{{- end -}}

{{- define "hello-world.hello.name" -}}
{{ .Release.Name }}-hello
{{- end -}}

{{- define "hello-world.greeter.selectorLabels" -}}
app.kubernetes.io/name: greeter
app.kubernetes.io/instance: {{ .Release.Name }}
{{- end -}}

{{- define "hello-world.hello.selectorLabels" -}}
app.kubernetes.io/name: hello
app.kubernetes.io/instance: {{ .Release.Name }}
{{- end -}}
