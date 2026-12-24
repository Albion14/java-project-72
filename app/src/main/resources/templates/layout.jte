@param String title
@param String flashMessage = null
@param gg.jte.Content content
<!doctype html>
<html lang="ru">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>${title}</title>
    <link rel="stylesheet" href="/css/main.css">
</head>
<body class="min-h-screen bg-slate-50 text-slate-900">
<nav class="bg-slate-900 text-white">
    <div class="mx-auto max-w-5xl px-6 py-4">
        <a class="font-semibold" href="/">Анализатор страниц</a>
        <a class="ml-6" href="/urls">Сайты</a>
    </div>
</nav>
<main class="mx-auto max-w-5xl px-6 py-10">
    @if(flashMessage != null)
        <div role="alert" class="mb-6 rounded border border-blue-300 bg-blue-50 p-4">${flashMessage}</div>
    @endif
    ${content}
</main>
</body>
</html>
