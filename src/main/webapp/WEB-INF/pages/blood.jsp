<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="Blood types" active="blood">
    <div class="head"><h1>${f:t('Who can give blood to whom')}</h1></div>
    <p>${f:t('Read across: the person on the left can give to the types marked with a dot.')}</p>
    <div class="scroll">
        <table class="blood">
            <thead><tr><th scope="col">${f:t('Gives')}</th><c:forEach items="${bloodTypes}" var="to"><th scope="col">${f:t(to.name)}</th></c:forEach></tr></thead>
            <tbody>
            <c:forEach items="${bloodTypes}" var="from">
                <tr><th scope="row">${f:t(from.name)}</th>
                    <c:forEach items="${bloodTypes}" var="to">
                        <c:set var="yes" value="false"/>
                        <c:forEach items="${from.receivers}" var="r"><c:if test="${r.id eq to.id}"><c:set var="yes" value="true"/></c:if></c:forEach>
                        <td class="${yes ? 'yes' : 'no'}"><span class="hidden">${f:t(yes ? 'yes' : 'no')}</span></td>
                    </c:forEach></tr>
            </c:forEach>
            </tbody>
        </table>
    </div>
</m:page>
