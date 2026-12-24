@import hexlet.code.model.Url
@import java.time.format.DateTimeFormatter
@param Url url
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
    <div class="mt-6">
        <a href="/"
           class="inline-block rounded bg-blue-600 px-4 py-2 font-semibold text-white hover:bg-blue-700">
            Назад
        </a>
    </div>
`)
