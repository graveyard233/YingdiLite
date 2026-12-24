package com.graveyard.core.designsystem.icons

import androidx.compose.ui.graphics.vector.ImageVector

/**
 * 应用内手写图标的登记表：每个条目就是一张图标。
 *
 * 目前底部导航栏的 4 个目的地各自有「线性 + 填充」两张图标，因此它们分别登记为独立条目；
 * 只有单一版本的图标直接补一条即可，本类不涉及选中语义。
 * 新增图标文件后在这里补一条，并在调用处直接交给 Material 3 的 `Icon` 渲染。
 */
enum class AppIcon(val imageVector: ImageVector) {
    News(news),
    NewsFill(newsFill),
    Community(community),
    CommunityFill(communityFill),
    Cards(cards),
    CardsFill(cardsFill),
    AccountCircle(accountCircle),
    AccountCircleFill(accountCircleFill),
    Search(searchIcon),
    Tune(tuneIcon),
    Notifications(notificationsIcon),
    Comment(commentIcon),
    Edit(editIcon),
    Image(imageIcon),
    ContentCopy(contentCopyIcon),
    Share(shareIcon),
    Refresh(refreshIcon),
    Menu(menu),
    DragHandle(dragHandle),
    Add(addIcon),
    Close(closeIcon),
    Sync(sync),
    ArrowBack(arrowBack),
    MoreVert(moreVert),
    ThumbDown(thumbDown),
    ThumbDownFill(thumbDownFill),
    Download(download),
    Favorite(favorite),
    FavoriteFill(favoriteFill),
    Fire(fire),
    FireFill(fireFill),
    ToTop(toTop),
    Reply(reply),
    Check(check),
    SortAscending(sortAscending),
    SortDescending(sortDescending),
    Palette(palette),
    Language(language),
    Storage(storage),
    Info(info),
    ChevronRight(chevronRight),
    ExpandMore(expandMore),
    Logout(logoutIcon),
    CalendarCheck(calendarCheck),
    Keyboard(keyboard),
    Sticker(sticker),
    PersonAdd(personAdd),
    PersonRemove(personRemove),
    Block(block),
    VisibilityOff(visibilityOff),
    Delete(deleteIcon),
    PlayArrow(playArrowIcon),
    Clock(clockIcon),
    SwapVert(swapVertIcon),
    ArcaneDust(arcaneDustIcon),
    Filter(filter_list),
}
