import request from '@/utils/request'

/**
 * 旧文件仍被其他记录引用时，服务器会保留它。
 * @param {String} fileUrl 文件的相对路径或绝对URL
 */
export function destroyFileApi(fileUrl) {
    return request({
        url: '/system/file/delete',
        method: 'post',
        params: { fileUrl }
    })
}
