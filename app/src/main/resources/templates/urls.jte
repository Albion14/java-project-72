@import hexlet.code.model.UrlWithLastCheck
@import java.time.format.DateTimeFormatter
@param java.util.List<UrlWithLastCheck> urls
@param String flashMessage = null
@template.layout(title = "Сайты", flashMessage = flashMessage, content = @`
    <h1 class="mb-6 text-3xl font-bold">Сайты</h1>
    <table data-test="urls" class="w-full border-collapse bg-white text-left shadow-sm">
        <thead>
        <tr class="border-b">
            <th class="p-3">ID</th>
            <th class="p-3">Имя</th>
            <th class="p-3">Дата создания</th>
            <th class="p-3">Последняя проверка</th>
            <th class="p-3">Код ответа</th>
        </tr>
        </thead>
        <tbody>
        @for(UrlWithLastCheck item : urls)
            <tr class="border-b">
                <td class="p-3">${item.url().id()}</td>
                <td class="p-3"><a class="text-blue-700 underline" href="/urls/${item.url().id()}">${item.url().name()}</a></td>
                <td class="p-3">${item.url().createdAt().toLocalDateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))}</td>
                @if(item.lastCheck() != null)
                    <td class="p-3">${item.lastCheck().createdAt().toLocalDateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))}</td>
                    <td class="p-3">${item.lastCheck().statusCode()}</td>
                @else
                    <td class="p-3">—</td>
                    <td class="p-3">—</td>
                @endif
            </tr>
        @endfor
        </tbody>
    </table>
`)
