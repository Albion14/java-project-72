@import hexlet.code.model.Url
@import java.time.format.DateTimeFormatter
@param java.util.List<Url> urls
@param String flashMessage = null
@template.layout(title = "Сайты", flashMessage = flashMessage, content = @`
    <h1 class="mb-6 text-3xl font-bold">Сайты</h1>
    <table data-test="urls" class="w-full border-collapse bg-white text-left shadow-sm">
        <thead>
        <tr class="border-b">
            <th class="p-3">ID</th>
            <th class="p-3">Имя</th>
            <th class="p-3">Дата создания</th>
        </tr>
        </thead>
        <tbody>
        @for(Url url : urls)
            <tr class="border-b">
                <td class="p-3">${url.id()}</td>
                <td class="p-3"><a class="text-blue-700 underline" href="/urls/${url.id()}">${url.name()}</a></td>
                <td class="p-3">${url.createdAt().toLocalDateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))}</td>
            </tr>
        @endfor
        </tbody>
    </table>
`)
