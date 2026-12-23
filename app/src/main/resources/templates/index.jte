@param String flashMessage = null
@template.layout(title = "Анализатор страниц", flashMessage = flashMessage, content = @`
    <section class="rounded-lg bg-white p-8 shadow-sm">
        <h1 class="mb-3 text-3xl font-bold">Анализатор страниц</h1>
        <p class="mb-8 text-slate-600">Бесплатно проверяйте сайты на SEO пригодность</p>
        <form action="/urls" method="post" class="flex flex-col gap-3 sm:flex-row">
            <label class="sr-only" for="url">Url для проверки</label>
            <input id="url" name="url" type="url" placeholder="Url для проверки" class="min-w-0 flex-1 rounded border-slate-300">
            <button type="submit" class="rounded bg-blue-600 px-5 py-2 font-semibold text-white">Проверить</button>
        </form>
    </section>
`)
