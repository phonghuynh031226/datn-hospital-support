import { Cloudinary } from '@cloudinary/url-gen'
import { fill, scale } from '@cloudinary/url-gen/actions/resize'
import { autoGravity } from '@cloudinary/url-gen/qualifiers/gravity'

// Khởi tạo Cloudinary instance với cloudName của bạn
export const cld = new Cloudinary({
  cloud: {
    cloudName: import.meta.env.VITE_CLOUDINARY_CLOUD_NAME || 'hn9iwpgl'
  },
  url: {
    secure: true
  }
})

/**
 * Trích xuất public_id từ URL Cloudinary nếu cần
 * @param {string} url - URL dạng https://res.cloudinary.com/.../upload/v123/hospital_support/news/xyz.jpg
 * @returns {string} public_id
 */
export function extractPublicId(url) {
  if (!url || typeof url !== 'string') return ''
  if (!url.includes('cloudinary.com')) return url

  const parts = url.split('/upload/')
  if (parts.length < 2) return url

  // Lấy phần sau /upload/ (bỏ qua version /v123/ nếu có)
  let pathAfterUpload = parts[1]
  pathAfterUpload = pathAfterUpload.replace(/^v\d+\//, '')

  // Bỏ phần extension đuôi file (.jpg, .png, ...)
  const dotIndex = pathAfterUpload.lastIndexOf('.')
  if (dotIndex !== -1) {
    pathAfterUpload = pathAfterUpload.substring(0, dotIndex)
  }

  return pathAfterUpload
}

/**
 * Tạo đối tượng CloudinaryImage được tối ưu crop fill theo kích thước mong muốn
 * @param {string} publicIdOrUrl - Public ID hoặc URL Cloudinary
 * @param {number} width - Chiều rộng mong muốn (mặc định 400)
 * @param {number} height - Chiều cao mong muốn (mặc định 250)
 * @returns {CloudinaryImage}
 */
export function getOptimizedImage(publicIdOrUrl, width = 400, height = 250) {
  const publicId = extractPublicId(publicIdOrUrl)
  const img = cld.image(publicId)
  img.resize(fill().width(width).height(height).gravity(autoGravity()))
  return img
}

/**
 * Tạo ảnh avatar hình vuông bo tròn / căn chỉnh khuôn mặt
 * @param {string} publicIdOrUrl - Public ID hoặc URL Cloudinary
 * @param {number} size - Kích thước cạnh vuông (mặc định 200)
 * @returns {CloudinaryImage}
 */
export function getAvatarImage(publicIdOrUrl, size = 200) {
  const publicId = extractPublicId(publicIdOrUrl)
  const img = cld.image(publicId)
  img.resize(fill().width(size).height(size))
  return img
}
