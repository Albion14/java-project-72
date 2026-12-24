@import hexlet.code.model.Url
@import hexlet.code.model.UrlCheck
@import java.time.format.DateTimeFormatter
@param Url url
@param java.util.List<UrlCheck> checks
@param String flashMessage = null
@template.layout(title = url.name(), flashMessage = flashMessage, content = @`
    <h1 class="mb-6 text-3xl font-bold">Информация о сайте</h1>
    <table data-test="url" class="w-full border-collapse bg-white text-left shadow-sm">
        <tbody>
        <tr class="border-b"><th class="p-3">ID</th><td class="p-3">${url.id()}</td></tr>
        <tr class="border-b"><th class="p-3">Имя</th><td class="p-3">${url.name()}</td></tr>
        <tr class="border-b"><th class="p-3">Дата создания</th><td class="p-3">${url.createdAt().toLocalDateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))}</td></tr>
        </tbody>
    </table>

    <form action="/urls/${url.id()}/checks" method="post" class="mt-6">
        <button type="submit" class="rounded bg-blue-600 px-4 py-2 font-semibold text-white hover:bg-blue-700">
            Запустить проверку
        </button>
    </form>

    <h2 class="mb-4 mt-10 text-2xl font-bold">Проверки</h2>
    <table data-test="checks" class="w-full border-collapse bg-white text-left shadow-sm">
        <thead>
        <tr class="border-b">
            <th class="p-3">ID</th>
            <th class="p-3">Код ответа</th>
            <th class="p-3">h1</th>
            <th class="p-3">title</th>
            <th class="p-3">description</th>
            <th class="p-3">Дата создания</th>
        </tr>
        </thead>
        <tbody>
        @for(UrlCheck check : checks)
            <tr class="border-b">
                <td class="p-3">${check.id()}</td>
                <td class="p-3">${check.statusCode()}</td>
                <td class="p-3">${check.h1() == null || check.h1().length() <= 200 ? check.h1() : check.h1().substring(0, 200) + "..."}</td>
                <td class="p-3">${check.title() == null || check.title().length() <= 200 ? check.title() : check.title().substring(0, 200) + "..."}</td>
                <td class="p-3">${check.description() == null || check.description().length() <= 200 ? check.description() : check.description().substring(0, 200) + "..."}</td>
                <td class="p-3">${check.createdAt().toLocalDateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))}</td>
            </tr>
        @endfor
        </tbody>
    </table>
    <div class="mt-6">
        <a href="/"
           class="inline-block rounded bg-blue-600 px-4 py-2 font-semibold text-white hover:bg-blue-700">
            Назад
        </a>
    </div>
`)
